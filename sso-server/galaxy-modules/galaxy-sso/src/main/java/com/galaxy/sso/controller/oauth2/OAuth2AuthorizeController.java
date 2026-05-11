package com.galaxy.sso.controller.oauth2;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.hutool.core.util.StrUtil;
import com.galaxy.sso.config.SsoFrontendProperties;
import com.galaxy.sso.service.OAuth2Service;
import com.galaxy.sso.util.OAuth2UrlBuilder;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * OAuth2 授权控制器
 * 符合 RFC 6749 标准：授权端点返回 HTTP 302 重定向
 *
 * @author galaxy
 */
@Tag(name = "OAuth2授权管理", description = "OAuth2协议授权相关接口")
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/oauth2")
public class OAuth2AuthorizeController {

    private final OAuth2Service oauth2Service;
    private final SsoFrontendProperties frontendProperties;

    /**
     * OAuth2 授权端点（符合 RFC 6749 标准）
     *
     * 浏览器直接访问此端点，服务端通过 HTTP 302 重定向控制流程
     *
     * 流程：
     * 1. 未登录 → 302 重定向到前端登录页
     * 2. 已登录需要确认 → 302 重定向到前端授权确认页
     * 3. 已登录无需确认 → 生成授权码，302 重定向回客户端
     *
     * @param clientId     客户端ID
     * @param redirectUri  重定向URI
     * @param responseType 响应类型（必须为 code）
     * @param scope        授权范围
     * @param state        状态参数
     * @param tgtId        TGT ID（Cookie: Sso-TGT）
     * @param response     HTTP响应（用于重定向）
     */
    @Operation(summary = "OAuth2授权端点（RFC 6749标准）")
    @GetMapping("/authorize")
    public void authorize(
            @Parameter(description = "客户端ID") @RequestParam(name = "client_id") String clientId,
            @Parameter(description = "重定向URI") @RequestParam(name = "redirect_uri") String redirectUri,
            @Parameter(description = "响应类型") @RequestParam(name = "response_type") String responseType,
            @Parameter(description = "授权范围") @RequestParam(required = false) String scope,
            @Parameter(description = "状态参数") @RequestParam(required = false) String state,
            @CookieValue(value = "Sso-TGT", required = false) String tgtId,
            HttpServletResponse response) throws IOException {

        log.info("OAuth2授权请求: clientId={}, redirectUri={}, responseType={}, scope={}",
            clientId, redirectUri, responseType, scope);

        // 1. 验证客户端
        if (!oauth2Service.validateRedirectUri(clientId, redirectUri)) {
            log.warn("OAuth2授权失败: 无效的客户端或重定向URI");
            String errorUrl = OAuth2UrlBuilder.buildErrorUrl(redirectUri, "invalid_client", "无效的客户端或重定向URI", state);
            response.sendRedirect(errorUrl);
            return;
        }

        // 2. 验证 response_type（RFC 6749 只支持 code）
        if (!"code".equals(responseType)) {
            log.warn("OAuth2授权失败: 不支持的response_type={}", responseType);
            String errorUrl = OAuth2UrlBuilder.buildErrorUrl(redirectUri, "unsupported_response_type", "不支持的响应类型，仅支持code", state);
            response.sendRedirect(errorUrl);
            return;
        }

        // 3. 检查登录状态（通过 Cookie 中的 TGT）
        boolean isLoggedIn = StrUtil.isNotBlank(tgtId) && oauth2Service.isValidTgt(tgtId);

        if (!isLoggedIn) {
            // ===== 未登录：302 重定向到前端登录页 =====
            String loginUrl = buildOAuth2LoginUrl(clientId, redirectUri, scope, state);
            log.info("用户未登录，302重定向到登录页: {}", loginUrl);
            response.sendRedirect(loginUrl);
            return;
        }

        // 4. 已登录，检查是否需要授权确认
        boolean needConsent = oauth2Service.needConsent(clientId, tgtId, scope);

        if (needConsent) {
            // ===== 需确认：302 重定向到前端授权确认页 =====
            String consentUrl = buildConsentUrl(clientId, redirectUri, scope, state, tgtId);
            log.info("需要授权确认，302重定向到确认页: {}", consentUrl);
            response.sendRedirect(consentUrl);
            return;
        }

        // 5. 已登录且无需确认：生成授权码，302 重定向回客户端
        Long userId = oauth2Service.getUserIdByTgt(tgtId);
        if (userId == null) {
            log.warn("OAuth2授权失败: 无法获取用户ID");
            String errorUrl = OAuth2UrlBuilder.buildErrorUrl(redirectUri, "server_error", "无法获取用户信息", state);
            response.sendRedirect(errorUrl);
            return;
        }

        String code = oauth2Service.generateAuthorizationCode(clientId, redirectUri, scope, userId);
        String successUrl = OAuth2UrlBuilder.buildSuccessUrl(redirectUri, code, state);
        log.info("授权成功，生成code={}，302重定向回客户端: {}", code, successUrl);
        response.sendRedirect(successUrl);
    }

    /**
     * OAuth2 授权提交（用户确认授权）
     *
     * 前端授权确认页调用此接口
     *
     * @param request 授权请求
     * @param tgtId   TGT ID（Cookie）
     * @return 授权结果
     */
    @Operation(summary = "OAuth2授权提交")
    @PostMapping("/authorize")
    public AuthorizeResult authorizeSubmit(
            @RequestBody AuthorizeRequest request,
            @CookieValue(value = "Sso-TGT", required = false) String tgtId) {

        log.info("OAuth2授权提交: clientId={}, approved={}", request.getClientId(), request.getUserApproved());

        AuthorizeResult result = new AuthorizeResult();

        // 检查登录状态
        if (StrUtil.isBlank(tgtId) || !oauth2Service.isValidTgt(tgtId)) {
            result.setSuccess(false);
            result.setError("unauthorized");
            result.setErrorDescription("用户未登录");
            return result;
        }

        // 用户拒绝授权
        if (!Boolean.TRUE.equals(request.getUserApproved())) {
            result.setSuccess(false);
            result.setError("access_denied");
            result.setErrorDescription("用户拒绝授权");
            result.setRedirectUrl(OAuth2UrlBuilder.buildErrorUrl(request.getRedirectUri(), "access_denied", "用户拒绝授权", request.getState()));
            return result;
        }

        // 获取用户ID并生成授权码
        Long userId = oauth2Service.getUserIdByTgt(tgtId);
        String code = oauth2Service.generateAuthorizationCode(
                request.getClientId(),
                request.getRedirectUri(),
                request.getScope(),
                userId);

        result.setSuccess(true);
        result.setCode(code);
        result.setRedirectUrl(OAuth2UrlBuilder.buildSuccessUrl(request.getRedirectUri(), code, request.getState()));

        log.info("OAuth2授权成功: code={}", code);
        return result;
    }

    // ========== URL 构建方法 ==========

    /**
     * 构建 OAuth2 登录页 URL
     *
     * 参数说明：
     * - oauth_client_id: 客户端ID，让前端知道是哪个应用请求授权
     * - redirect_uri: 回调地址，登录成功后回到 OAuth2 流程
     * - scope, state: OAuth2 参数，传递给前端保存
     * - continue: 登录成功后回到授权端点继续流程
     */
    private String buildOAuth2LoginUrl(String clientId, String redirectUri, String scope, String state) {
        StringBuilder url = new StringBuilder(frontendProperties.getLoginUrl());
        url.append("?oauth_client_id=").append(OAuth2UrlBuilder.encode(clientId));
        url.append("&redirect_uri=").append(OAuth2UrlBuilder.encode(redirectUri));
        if (StrUtil.isNotBlank(scope)) {
            url.append("&scope=").append(OAuth2UrlBuilder.encode(scope));
        }
        if (StrUtil.isNotBlank(state)) {
            url.append("&state=").append(OAuth2UrlBuilder.encode(state));
        }
        // 添加 continue 参数，告诉前端登录成功后回到 OAuth2 授权流程
        String continueUrl = frontendProperties.getBaseUrl() + "/oauth2/authorize" +
            "?client_id=" + OAuth2UrlBuilder.encode(clientId) +
            "&redirect_uri=" + OAuth2UrlBuilder.encode(redirectUri) +
            "&response_type=code";
        if (StrUtil.isNotBlank(scope)) {
            continueUrl += "&scope=" + OAuth2UrlBuilder.encode(scope);
        }
        if (StrUtil.isNotBlank(state)) {
            continueUrl += "&state=" + OAuth2UrlBuilder.encode(state);
        }
        url.append("&continue=").append(OAuth2UrlBuilder.encode(continueUrl));
        return url.toString();
    }

    /**
     * 构建授权确认页 URL
     */
    private String buildConsentUrl(String clientId, String redirectUri, String scope, String state, String tgtId) {
        StringBuilder url = new StringBuilder(frontendProperties.getConsentUrl());
        url.append("?oauth_client_id=").append(OAuth2UrlBuilder.encode(clientId));
        url.append("&redirect_uri=").append(OAuth2UrlBuilder.encode(redirectUri));
        if (StrUtil.isNotBlank(scope)) {
            url.append("&scope=").append(OAuth2UrlBuilder.encode(scope));
        }
        if (StrUtil.isNotBlank(state)) {
            url.append("&state=").append(OAuth2UrlBuilder.encode(state));
        }
        return url.toString();
    }

    // ========== 内部类 ==========

    /**
     * OAuth2 授权请求体
     */
    @lombok.Data
    public static class AuthorizeRequest {
        private String clientId;
        private String redirectUri;
        private String scope;
        private String state;
        private Boolean userApproved;
    }

    /**
     * OAuth2 授权结果
     */
    @lombok.Data
    public static class AuthorizeResult {
        private boolean success;
        private String code;
        private String redirectUrl;
        private String error;
        private String errorDescription;
    }
}
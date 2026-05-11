package com.galaxy.sso.controller.oauth2;

import cn.dev33.satoken.annotation.SaIgnore;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.service.OAuth2Service;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * OAuth2 Token控制器
 * 符合 OAuth2 RFC 6749 / RFC 7009 / OIDC Session Management 标准：
 * - 成功响应：直接返回 Token JSON（无包装）
 * - 错误响应：返回 {"error": "...", "error_description": "..."} + HTTP 400/401
 *
 * 支持两种客户端认证方式：
 * 1. HTTP Basic Auth: Authorization: Basic base64(client_id:client_secret)
 * 2. 请求体参数: client_id & client_secret
 *
 * 端点职责区分：
 * - /oauth2/revoke: RFC 7009 Token撤销，仅撤销单个Token，不销毁TGT
 * - /oauth2/end_session: OIDC Session Management，销毁TGT和所有Token（单点退出）
 *
 * @author galaxy
 */
@Tag(name = "OAuth2 Token管理", description = "OAuth2协议Token相关接口")
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/oauth2")
public class OAuth2TokenController {

    private final OAuth2Service oauth2Service;

    /**
     * Token端点
     * 符合 OAuth2 RFC 6749 标准，直接返回 Token JSON（无 R 包装）
     *
     * @param grant_type    授权类型
     * @param code         授权码（authorization_code时必填）
     * @param redirect_uri  重定向URI
     * @param client_id     客户端ID（可选，Basic Auth时可省略）
     * @param client_secret 客户端密钥（可选，Basic Auth时可省略）
     * @param authorization Authorization头（Basic认证）
     * @param refresh_token Refresh Token（refresh_token时必填）
     * @param scope        授权范围
     * @return Token信息（成功）或 OAuth2 错误响应（失败）
     */
    @Operation(summary = "Token端点")
    @PostMapping(value = "/token", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> token(
            @Parameter(description = "授权类型") @RequestParam String grant_type,
            @Parameter(description = "授权码") @RequestParam(required = false) String code,
            @Parameter(description = "重定向URI") @RequestParam(required = false) String redirect_uri,
            @Parameter(description = "客户端ID（可选）") @RequestParam(required = false) String client_id,
            @Parameter(description = "客户端密钥（可选）") @RequestParam(required = false) String client_secret,
            @Parameter(description = "Authorization头") @RequestHeader(value = "Authorization", required = false) String authorization,
            @Parameter(description = "Refresh Token") @RequestParam(required = false) String refresh_token,
            @Parameter(description = "授权范围") @RequestParam(required = false) String scope) {

        // 从 Basic Auth 提取 client_id/client_secret（如果请求体中没有）
        if (client_id == null || client_secret == null) {
            String[] credentials = extractBasicAuth(authorization);
            if (credentials != null) {
                client_id = credentials[0];
                client_secret = credentials[1];
            }
        }

        // 验证客户端认证参数
        if (client_id == null || client_secret == null) {
            return oauth2Error(HttpStatus.BAD_REQUEST, "invalid_client",
                    "缺少客户端认证参数，请通过 Basic Auth 或请求体参数提供 client_id 和 client_secret");
        }

        // 验证客户端有效性（统一在 Controller 中验证）
        SsoAppVo app = oauth2Service.validateClient(client_id, client_secret);
        if (app == null) {
            return oauth2Error(HttpStatus.UNAUTHORIZED, "invalid_client", "无效的client_id或client_secret");
        }

        OAuth2AccessToken token;
        switch (grant_type) {
            case "authorization_code":
                if (code == null) {
                    return oauth2Error(HttpStatus.BAD_REQUEST, "invalid_request", "缺少授权码参数 code");
                }
                token = oauth2Service.tokenByCodeVerified(code, app, redirect_uri);
                break;
            case "refresh_token":
                if (refresh_token == null) {
                    return oauth2Error(HttpStatus.BAD_REQUEST, "invalid_request", "缺少 refresh_token 参数");
                }
                token = oauth2Service.refreshTokenVerified(refresh_token, app);
                break;
            case "client_credentials":
                token = oauth2Service.tokenByClientCredentials(client_id, client_secret, scope);
                break;
            default:
                return oauth2Error(HttpStatus.BAD_REQUEST, "unsupported_grant_type",
                        "不支持的授权类型: " + grant_type);
        }

        // Token 获取失败（如无效授权码、客户端验证失败等）
        if (token == null) {
            return oauth2Error(HttpStatus.UNAUTHORIZED, "invalid_grant", "授权验证失败");
        }

        // 成功：直接返回 Token JSON（符合 OAuth2 标准）
        return ResponseEntity.ok(token);
    }

    /**
     * 用户信息端点
     * 符合 OAuth2 RFC 7662 标准
     *
     * @param authorization Authorization头（Bearer Token）
     * @return 用户信息
     */
    @Operation(summary = "用户信息端点")
    @GetMapping(value = "/userinfo", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> userinfo(
            @Parameter(description = "Authorization头") @RequestHeader(value = "Authorization", required = false) String authorization) {

        String token = extractBearerToken(authorization);
        if (token == null) {
            return oauth2Error(HttpStatus.UNAUTHORIZED, "invalid_token", "缺少 Access Token");
        }

        Map<String, Object> userInfo = oauth2Service.getUserInfo(token);
        if (userInfo == null) {
            return oauth2Error(HttpStatus.UNAUTHORIZED, "invalid_token", "Token 无效或已过期");
        }

        return ResponseEntity.ok(userInfo);
    }

    /**
     * Token撤销端点（RFC 7009）
     *
     * 仅撤销指定的 Access Token 或 Refresh Token，不销毁 TGT，不影响其他应用的登录状态。
     * 适用场景：Token泄露紧急撤销、应用主动丢弃Token、切换账户等。
     *
     * @param token        Access Token 或 Refresh Token
     * @param token_type_hint Token类型提示（可选：access_token 或 refresh_token）
     * @param client_id     客户端ID（可选）
     * @param client_secret 客户端密钥（可选）
     * @param authorization Authorization头（Basic认证）
     * @return 撤销结果（HTTP 200 空响应）
     */
    @Operation(summary = "Token撤销端点（RFC 7009）",
               description = "仅撤销单个Token，不销毁TGT，不影响其他应用登录状态")
    @PostMapping(value = "/revoke", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> revoke(
            @Parameter(description = "Access Token 或 Refresh Token") @RequestParam String token,
            @Parameter(description = "Token类型提示（access_token/refresh_token）") @RequestParam(required = false) String token_type_hint,
            @Parameter(description = "客户端ID（可选）") @RequestParam(required = false) String client_id,
            @Parameter(description = "客户端密钥（可选）") @RequestParam(required = false) String client_secret,
            @Parameter(description = "Authorization头") @RequestHeader(value = "Authorization", required = false) String authorization) {

        // 从 Basic Auth 提取 client_id/client_secret（如果请求体中没有）
        if (client_id == null || client_secret == null) {
            String[] credentials = extractBasicAuth(authorization);
            if (credentials != null) {
                client_id = credentials[0];
                client_secret = credentials[1];
            }
        }

        // 验证客户端认证参数
        if (client_id == null || client_secret == null) {
            return oauth2Error(HttpStatus.BAD_REQUEST, "invalid_client", "缺少客户端认证参数");
        }

        // 验证客户端有效性（统一在 Controller 中验证）
        SsoAppVo app = oauth2Service.validateClient(client_id, client_secret);
        if (app == null) {
            return oauth2Error(HttpStatus.UNAUTHORIZED, "invalid_client", "无效的client_id或client_secret");
        }

        // RFC 7009: 撤销Token（仅撤销Token，不销毁TGT）
        oauth2Service.revokeTokenVerified(token, app);

        // RFC 7009: 撤销成功返回 HTTP 200 空响应
        return ResponseEntity.ok().build();
    }

    /**
     * OIDC Session Management - 结束会话端点（GET请求，浏览器调用）
     *
     * 符合 OIDC Session Management 1.0 规范，通过浏览器重定向调用。
     * 销毁用户的 TGT 和所有关联的 Token，触发单点退出。
     *
     * 参数：
     * - token: Access Token 或 Refresh Token（用于识别用户会话）
     * - client_id: 客户端ID（用于验证重定向地址）
     * - post_logout_redirect_uri: 退出后重定向地址（需在客户端注册）
     * - state: 状态参数（重定向时原样返回）
     *
     * @param token Access Token 或 Refresh Token
     * @param client_id 客户端ID（用于验证重定向地址）
     * @param post_logout_redirect_uri 退出后重定向地址
     * @param state 状态参数
     * @param response HTTP响应
     */
    @Operation(summary = "OIDC结束会话端点（GET-浏览器调用）",
               description = "符合OIDC标准，浏览器重定向调用，支持post_logout_redirect_uri")
    @GetMapping("/end_session")
    public void endSessionGet(
            @Parameter(description = "Access Token 或 Refresh Token") @RequestParam(required = false) String token,
            @Parameter(description = "客户端ID") @RequestParam(required = false) String client_id,
            @Parameter(description = "退出后重定向地址") @RequestParam(required = false) String post_logout_redirect_uri,
            @Parameter(description = "状态参数") @RequestParam(required = false) String state,
            HttpServletResponse response) throws IOException {

        // 如果提供了 Token，执行单点退出
        if (token != null && !token.isEmpty()) {
            oauth2Service.singleLogoutByToken(token);
        }

        // 处理重定向
        if (post_logout_redirect_uri != null && !post_logout_redirect_uri.isEmpty() && client_id != null) {
            // 验证重定向地址
            if (oauth2Service.validateRedirectUri(client_id, post_logout_redirect_uri)) {
                StringBuilder redirectUrl = new StringBuilder(post_logout_redirect_uri);
                if (state != null && !state.isEmpty()) {
                    redirectUrl.append("?state=").append(state);
                }
                response.sendRedirect(redirectUrl.toString());
                return;
            }
        }

        // 无有效重定向地址，跳转到SSO登录页或默认退出页面
        response.sendRedirect("/");
    }

    /**
     * OIDC Session Management - 结束会话端点（POST请求，后端调用）
     *
     * 适用于后端服务调用，返回 JSON 结果。
     * 使用 application/x-www-form-urlencoded 格式传递参数。
     * 销毁用户的 TGT 和所有关联的 Token，触发单点退出。
     *
     * @param token Access Token 或 Refresh Token
     * @param client_id 客户端ID
     * @param client_secret 客户端密钥
     * @param authorization Authorization头（Basic认证）
     * @return 退出结果
     */
    @Operation(summary = "OIDC结束会话端点（POST-后端调用）",
               description = "销毁TGT和所有Token，触发单点退出，返回JSON结果")
    @PostMapping(value = "/end_session")
    public ResponseEntity<?> endSessionPost(
            @Parameter(description = "Access Token 或 Refresh Token") @RequestParam String token,
            @Parameter(description = "客户端ID") @RequestParam(required = false) String client_id,
            @Parameter(description = "客户端密钥") @RequestParam(required = false) String client_secret,
            @Parameter(description = "Authorization头") @RequestHeader(value = "Authorization", required = false) String authorization) {

        // 从 Basic Auth 提取 client_id/client_secret
        if (client_id == null || client_secret == null) {
            String[] credentials = extractBasicAuth(authorization);
            if (credentials != null) {
                client_id = credentials[0];
                client_secret = credentials[1];
            }
        }

        // 验证客户端认证参数
        if (client_id == null || client_secret == null) {
            return oauth2Error(HttpStatus.BAD_REQUEST, "invalid_client", "缺少客户端认证参数");
        }

        // 验证客户端有效性（统一在 Controller 中验证）
        SsoAppVo app = oauth2Service.validateClient(client_id, client_secret);
        if (app == null) {
            return oauth2Error(HttpStatus.UNAUTHORIZED, "invalid_client", "无效的client_id或client_secret");
        }

        OAuth2AccessToken accessToken = oauth2Service.singleLogoutVerified(token, app);
        if (accessToken == null) {
            log.warn("OIDC end_session: Token无效或已过期，clientId={}", client_id);
        }


        // 返回成功响应
        Map<String, Object> result = new HashMap<>();
        result.put("status", "success");
        result.put("message", "会话已结束");
        return ResponseEntity.ok(result);
    }

    /**
     * 构建 OAuth2 标准错误响应
     * RFC 6749 Section 5.2
     *
     * @param status    HTTP 状态码
     * @param error     错误类型（invalid_request, invalid_client, invalid_grant, etc.）
     * @param description 错误描述
     * @return 错误响应
     */
    private ResponseEntity<Map<String, String>> oauth2Error(HttpStatus status, String error, String description) {
        Map<String, String> errorResponse = new HashMap<>();
        errorResponse.put("error", error);
        errorResponse.put("error_description", description);
        return ResponseEntity.status(status).body(errorResponse);
    }

    /**
     * 从Authorization头提取Bearer Token
     */
    private String extractBearerToken(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return null;
        }
        return authorization.substring(7);
    }

    /**
     * 从Authorization头提取Basic Auth凭证
     * @param authorization Authorization头（格式：Basic base64(client_id:client_secret)）
     * @return [client_id, client_secret] 或 null
     */
    private String[] extractBasicAuth(String authorization) {
        if (authorization == null || !authorization.startsWith("Basic ")) {
            return null;
        }
        try {
            String base64Credentials = authorization.substring(6).trim();
            String credentials = new String(Base64.getDecoder().decode(base64Credentials));
            int separatorIndex = credentials.indexOf(':');
            if (separatorIndex < 0) {
                log.warn("Basic Auth 格式错误：缺少分隔符");
                return null;
            }
            String clientId = credentials.substring(0, separatorIndex);
            String clientSecret = credentials.substring(separatorIndex + 1);
            return new String[]{clientId, clientSecret};
        } catch (Exception e) {
            log.warn("Basic Auth 解析失败: {}", e.getMessage());
            return null;
        }
    }

}
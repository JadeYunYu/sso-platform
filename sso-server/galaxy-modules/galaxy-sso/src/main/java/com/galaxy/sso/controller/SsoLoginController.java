package com.galaxy.sso.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.galaxy.common.core.constant.SystemConstants;
import com.galaxy.common.core.domain.R;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.core.utils.MessageUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.core.utils.ValidatorUtils;
import com.galaxy.common.encrypt.annotation.ApiEncrypt;
import com.galaxy.common.json.utils.JsonUtils;
import com.galaxy.common.log.annotation.Log;
import com.galaxy.common.log.enums.BusinessType;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.sso.config.CasProperties;
import com.galaxy.sso.config.SsoFrontendProperties;
import com.galaxy.sso.domain.dto.ConsentRequest;
import com.galaxy.sso.domain.dto.RequestInfo;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.vo.LogoutResult;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.service.CasService;
import com.galaxy.sso.service.ISsoAuthLogService;
import com.galaxy.sso.service.OAuth2Service;
import com.galaxy.sso.service.SsoLoginService;
import com.galaxy.sso.service.impl.SsoAuthLogServiceImpl;
import com.galaxy.system.domain.vo.SysClientVo;
import com.galaxy.system.service.ISysClientService;
import com.galaxy.system.service.SysLoginService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * SSO统一登录控制器
 * 支持三种登录模式：直接登录、CAS、OAuth2
 *
 * 替代原 AuthController 和 CasLoginController，统一入口
 *
 * @author galaxy
 */
@Tag(name = "SSO统一登录", description = "统一登录入口，支持直接登录/CAS/OAuth2")
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/sso")
public class SsoLoginController {

    private final SsoLoginService ssoLoginService;
    private final ISysClientService clientService;
    private final SysLoginService sysLoginService;
    private final CasService casService;
    private final OAuth2Service oauth2Service;
    private final CasProperties casProperties;
    private final SsoFrontendProperties frontendProperties;
    private final ISsoAuthLogService authLogService;

    /**
     * 统一登录接口
     *
     * 核心流程：
     * 1. 使用 IAuthStrategy.login 进行认证（生成 Sa-Token access_token）
     * 2. 根据参数判断模式：
     *    - 无额外参数 → 直接登录，返回 LoginVo
     *    - 有 service → CAS模式，创建TGT+ST，返回重定向URL
     *    - 有 oauthClientId → OAuth2模式，创建TGT，返回授权确认或重定向
     *
     * @param body 登录请求JSON
     * @return 登录结果
     */
    @Operation(summary = "统一登录")
    @PostMapping("/login")
    @ApiEncrypt
    public R<SsoLoginVo> login(@RequestBody String body) {
        SsoLoginBody loginBody = JsonUtils.parseObject(body, SsoLoginBody.class);
        ValidatorUtils.validate(loginBody);

        // 1. 获取 Sa-Token 客户端配置
        String clientId = loginBody.getClientId();      // Sa-Token 客户端（如 pc）
        String grantType = loginBody.getGrantType();    // 授权类型（如 password）
        SysClientVo client = clientService.queryByClientId(clientId);

        // 2. 校验客户端
        if (ObjectUtil.isNull(client) || !StringUtils.contains(client.getGrantType(), grantType)) {
            log.info("客户端id: {} 认证类型：{} 异常!", clientId, grantType);
            return R.fail(MessageUtils.message("auth.grant.type.error"));
        }
        if (!SystemConstants.NORMAL.equals(client.getStatus())) {
            return R.fail(MessageUtils.message("auth.grant.type.blocked"));
        }

        // 3. 执行统一登录
        try {
            SsoLoginVo loginVo = ssoLoginService.login(body, client, grantType);
            return R.ok(loginVo);
        } catch (Exception e) {
            log.error("登录失败: {}", e.getMessage());
            return R.fail(e.getMessage());
        }
    }

    /**
     * 登录状态检查
     *
     * 前端从 localStorage 获取 tgtId，通过请求参数传递
     * 后端从 Redis 验证 tgtId 是否有效
     *
     * @param service       CAS服务URL（业务应用的回调地址）
     * @param oauthClientId OAuth2客户端ID
     * @param redirectUri   重定向URI
     * @param scope         授权范围
     * @param state         状态参数
     * @param tgtId         TGT ID（从请求参数获取，前端localStorage存储）
     * @return 状态信息：{needLogin, redirectUrl, ticket} 或 {needLogin: true}
     */
    @Operation(summary = "登录状态检查")
    @GetMapping("/check")
    public R<Map<String, Object>> checkLoginStatus(
            @Parameter(description = "CAS服务URL") @RequestParam(required = false) String service,
            @Parameter(description = "OAuth2客户端ID") @RequestParam(name = "oauth_client_id", required = false) String oauthClientId,
            @Parameter(description = "重定向URI") @RequestParam(name = "redirect_uri", required = false) String redirectUri,
            @Parameter(description = "授权范围") @RequestParam(required = false) String scope,
            @Parameter(description = "状态参数") @RequestParam(required = false) String state,
            @Parameter(description = "TGT ID") @RequestParam(name = "tgt_id", required = false) String tgtId) {

        log.info("SSO登录状态检查: service={}, oauthClientId={}, tgtId={}", service, oauthClientId, tgtId);

        Map<String, Object> result = ssoLoginService.checkStatus(service, oauthClientId, redirectUri, scope, state, tgtId);
        return R.ok(result);
    }

    /**
     * 统一退出登录（POST方式）
     *
     * 同时销毁 Sa-Token 会话和 TGT
     *
     * @param service       登出后跳转地址
     * @param tgtId         TGT ID（从请求参数获取）
     * @param request       HTTP请求
     * @param response      HTTP响应
     * @return 登出结果
     */
    @Operation(summary = "退出登录(POST)")
    @Log(title = "退出登录", businessType = BusinessType.OTHER)
    @PostMapping("/logout")
    public R<Map<String, Object>> logout(
            @Parameter(description = "登出后跳转地址") @RequestParam(required = false) String service,
            @Parameter(description = "TGT ID") @RequestParam(name = "tgt_id", required = false) String tgtId,
            HttpServletRequest request,
            HttpServletResponse response) {

        log.info("SSO退出登录: service={}, tgtId={}", service, tgtId);

        // 获取用户信息（登出前获取）
        LoginUser loginUser = LoginHelper.getLoginUser();

        // 1. 销毁 Sa-Token 会话
        sysLoginService.logout();

        // 2. CAS单点登出（包含通知逻辑）
        LogoutResult result = casService.logout(tgtId);

        // 3. 记录登出日志
        authLogService.logLogout(tgtId, loginUser, service);

        Map<String, Object> data = new HashMap<>();
        data.put("success", result.isSuccess());
        data.put("message", "退出成功");
        if (service != null) {
            data.put("redirectUrl", service);
        }

        return R.ok("退出成功", data);
    }

    /**
     * OAuth2授权确认
     *
     * @param request 授权确认请求
     * @param tgtId   TGT ID（Cookie）
     * @return 授权结果
     */
    @Operation(summary = "OAuth2授权确认")
    @PostMapping("/consent")
    public R<Map<String, Object>> consent(
            @RequestBody ConsentRequest request,
            @CookieValue(value = "Sso-TGT", required = false) String tgtId) {

        // 从 TGT 获取用户信息（不依赖 Sa-Token session）
        if (tgtId == null || !oauth2Service.isValidTgt(tgtId)) {
            return R.fail("用户未登录或登录已过期");
        }

        Long userId = oauth2Service.getUserIdByTgt(tgtId);
        if (userId == null) {
            return R.fail("无法获取用户信息");
        }

        try {
            Map<String, Object> result = ssoLoginService.handleConsentByUserId(request, userId);
            return R.ok("授权成功", result);
        } catch (Exception e) {
            log.error("授权确认失败: {}", e.getMessage());
            return R.fail(e.getMessage());
        }
    }

    /**
     * CAS登录入口（前端应用调用）
     *
     * 类似 RDManageSystem 的 /casLogin 接口，统一处理 CAS 登录流程。
     * 前端应用只需调用此接口，无需配置 SSO 登录地址。
     *
     * 流程：
     * 1. 无 ticket → 返回 redirect（SSO统一登录页地址），前端跳转
     * 2. 有 ticket → 验证 ticket → 返回 token，前端存储并跳转目标页面
     *
     * @param ticket      ST票据（从SSO登录页回调带回）
     * @param service     服务URL（前端应用的回调地址，如 http://localhost:3001/login）
     * @param redirectUri 登录成功后跳转的目标页面（可选）
     * @param clientId    Sa-Token客户端ID（如 sso-admin-web）
     * @return 登录结果：{redirect, token, tgtId} 或 {redirect}
     */
    @Operation(summary = "CAS登录入口（前端应用调用）")
    @GetMapping("/cas/login")
    public R<Map<String, Object>> casLogin(
            @Parameter(description = "ST票据") @RequestParam(required = false) String ticket,
            @Parameter(description = "服务URL") @RequestParam(required = false) String service,
            @Parameter(description = "目标页面") @RequestParam(name = "redirect_uri", required = false) String redirectUri,
            @Parameter(description = "客户端ID") @RequestParam() String clientId) {

        log.info("CAS登录入口: ticket={}, service={}, redirectUri={}, clientId={}", ticket, service, redirectUri, clientId);

        Map<String, Object> result = new HashMap<>();

        try {
            // ===== 场景1: 无 ticket → 返回 SSO 登录地址 =====
            if (StrUtil.isBlank(ticket)) {
                // 获取配置的统一登录页地址（从前端配置获取）
                String ssoLoginUrl = frontendProperties.getLoginUrl();

                // 构建 service 参数（回调地址）
                // 如果前端传了 service，使用前端的值；否则使用默认值
                String serviceUrl = StrUtil.isNotBlank(service) ? service : buildDefaultServiceUrl(redirectUri);

                // 构建完整的 SSO 登录 URL
                String redirectUrl = ssoLoginUrl + "?service=" + URLEncoder.encode(serviceUrl, StandardCharsets.UTF_8);

                // 如果有目标页面，附加 redirect_uri 参数
                if (StrUtil.isNotBlank(redirectUri)) {
                    redirectUrl += "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8);
                }

                result.put("redirect", redirectUrl);
                log.info("无ticket，返回SSO登录地址: {}", redirectUrl);
                return R.ok(result);
            }

            // ===== 场景2: 有 ticket → 验证 ticket =====
            SsoLoginVo loginVo = ssoLoginService.validateTicketForFrontend(ticket, service, clientId);

            result.put("token", loginVo.getAccessToken());
            result.put("tgtId", loginVo.getTgtId());
            result.put("redirect", StrUtil.isNotBlank(redirectUri) ? redirectUri : "/");

            log.info("Ticket验证成功: token={}, redirect={}", loginVo.getAccessToken(), redirectUri);
            return R.ok(result);

        } catch (Exception e) {
            log.error("CAS登录失败: {}", e.getMessage());

            // 验证失败，返回错误信息和重定向地址
            result.put("redirect", "/");
            result.put("msg", e.getMessage());
            return R.ok(result);
        }
    }

    /**
     * 构建默认的 service URL
     */
    private String buildDefaultServiceUrl(String redirectUri) {
        // 默认回调到 login 页面
        String baseUrl = "/login";
        if (StrUtil.isNotBlank(redirectUri)) {
            baseUrl += "?redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8);
        }
        return baseUrl;
    }
}
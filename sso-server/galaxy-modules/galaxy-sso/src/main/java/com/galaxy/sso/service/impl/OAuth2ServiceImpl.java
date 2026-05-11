package com.galaxy.sso.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.SecureUtil;
import cn.hutool.json.JSONUtil;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.core.exception.ServiceException;
import com.galaxy.sso.config.OAuth2Properties;
import com.galaxy.sso.config.SsoSecurityProperties;
import com.galaxy.sso.constant.SsoConstants;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.ticket.OAuth2AuthorizationCode;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.ProtocolType;
import com.galaxy.sso.security.ServiceUrlValidator;
import com.galaxy.sso.security.ServiceUrlValidator.ValidationResult;
import com.galaxy.sso.service.*;
import com.galaxy.sso.strategy.SsoProtocolStrategy;
import com.galaxy.sso.util.OAuth2UrlBuilder;
import com.galaxy.system.domain.vo.SysUserVo;
import com.galaxy.system.service.ISysUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.galaxy.sso.constant.SsoConstants.SIGNATURE_ALGORITHM;

/**
 * OAuth2协议服务实现
 * 同时实现 OAuth2Service 和 SsoProtocolStrategy 接口
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class OAuth2ServiceImpl implements OAuth2Service, SsoProtocolStrategy {

    private final OAuth2Properties oauth2Properties;
    private final SsoSecurityProperties ssoSecurityProperties;
    private final TicketService ticketService;
    private final ISsoAppService ssoAppService;
    private final ISysUserService sysUserService;
    private final ServiceUrlValidator serviceUrlValidator;
    private final ISsoUserConsentService ssoUserConsentService;
    private final SsoLogoutService ssoLogoutService;
    private final ISsoAuthLogService ssoAuthLogService;

    private final RestTemplate restTemplate;

    private static final DateTimeFormatter ISO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

    // ========== SsoProtocolStrategy 接口实现 ==========

    @Override
    public boolean matches(SsoLoginBody loginBody) {
        // OAuth2模式：有oauthClientId参数
        return StrUtil.isNotBlank(loginBody.getOauthClientId());
    }

    @Override
    public SsoLoginVo login(SsoLoginBody loginBody, TicketGrantingTicket tgt, LoginUser loginUser) {
        String oauthClientId = loginBody.getOauthClientId();
        String scope = loginBody.getScope();
        String redirectUri = loginBody.getRedirectUri();
        String state = loginBody.getState();

        // 验证客户端
        SsoAppVo app = validateClient(oauthClientId, null);
        if (app == null) {
            throw new ServiceException("无效的client_id");
        }
        if (StrUtil.isNotBlank(redirectUri) && !validateRedirectUri(oauthClientId, redirectUri)) {
            throw new ServiceException("无效的redirect_uri");
        }

        SsoLoginVo loginVo = new SsoLoginVo();
        loginVo.setTgtId(tgt.getId());
        loginVo.setLoginMode(getProtocol().name());

        // 检查是否需要授权确认（默认不需要）
        boolean needConsent = needConsentInternal(oauthClientId, tgt.getId(), scope);

        if (needConsent) {
            loginVo.setNeedConsent(true);
            loginVo.setClientName(app.getAppName());
            loginVo.setScope(scope);
            log.info("OAuth2登录成功，需要授权确认: tgtId={}, clientId={}", tgt.getId(), oauthClientId);
        } else {
            // 直接生成授权码
            OAuth2AuthorizationCode authCode = ticketService.createAuthCode(
                tgt.getUserId(), oauthClientId, redirectUri, scope, state, null, tgt.getId());
            String redirectUrl = OAuth2UrlBuilder.buildSuccessUrl(redirectUri, authCode.getCode(), state);
            loginVo.setCode(authCode.getCode());
            loginVo.setRedirectUrl(redirectUrl);
            log.info("OAuth2登录成功，直接授权: tgtId={}, code={}, clientId={}",
                tgt.getId(), authCode.getCode(), oauthClientId);
        }

        return loginVo;
    }

    @Override
    public Map<String, Object> checkStatus(SsoLoginBody loginBody, String tgtId, boolean isLoggedIn) {
        Map<String, Object> result = new HashMap<>();
        String oauthClientId = loginBody.getOauthClientId();
        String scope = loginBody.getScope();
        String redirectUri = loginBody.getRedirectUri();
        String state = loginBody.getState();

        SsoAppVo app = ssoAppService.queryByClientId(oauthClientId);
        result.put("oauthClientId", oauthClientId);
        result.put("clientName", app != null ? app.getAppName() : oauthClientId);

        // 验证 redirectUri（安全检查）
        if (StrUtil.isNotBlank(redirectUri) && !validateRedirectUri(oauthClientId, redirectUri)) {
            log.warn("OAuth2状态检查：redirectUri验证失败: clientId={}, redirectUri={}", oauthClientId, redirectUri);
            result.put("error", "invalid_redirect_uri");
            result.put("errorDescription", "重定向地址未注册或不合法");
            return result;
        }

        if (isLoggedIn) {
            boolean needConsent = needConsentInternal(oauthClientId, tgtId, scope);
            result.put("needLogin", false);
            result.put("needConsent", needConsent);

            if (!needConsent) {
                TicketGrantingTicket tgt = ticketService.getTgt(tgtId);
                if (tgt != null) {
                    OAuth2AuthorizationCode authCode = ticketService.createAuthCode(
                        tgt.getUserId(), oauthClientId, redirectUri, scope, state, null, tgtId);
                    String redirectUrl = OAuth2UrlBuilder.buildSuccessUrl(redirectUri, authCode.getCode(), state);
                    result.put("code", authCode.getCode());
                    result.put("redirectUrl", redirectUrl);
                    log.info("OAuth2状态检查：已登录且无需确认，生成code={}", authCode.getCode());
                }
            } else {
                result.put("scope", scope);
                log.info("OAuth2状态检查：已登录但需要确认");
            }
        } else {
            result.put("needLogin", true);
            result.put("needConsent", false);
            log.info("OAuth2状态检查：未登录");
        }

        return result;
    }

    @Override
    public ProtocolType getProtocol() {
        return ProtocolType.oauth2;
    }

    @Override
    public int getPriority() {
        return 2; // 中等优先级
    }

    // ========== OAuth2Service 接口实现 ==========

    @Override
    public OAuth2AccessToken tokenByCode(String code, String clientId, String clientSecret, String redirectUri) {
        // 验证客户端
        SsoAppVo app = validateClient(clientId, clientSecret);
        if (app == null) {
            throw new ServiceException("无效的client_id或client_secret");
        }
        return tokenByCodeVerified(code, app, redirectUri);
    }

    @Override
    public OAuth2AccessToken tokenByCodeVerified(String code, SsoAppVo app, String redirectUri) {
        String clientId = app.getClientId();

        // 验证授权码
        OAuth2AuthorizationCode authCode = ticketService.validateAuthCode(code, clientId, redirectUri);
        if (authCode == null) {
            throw new ServiceException("无效的授权码");
        }

        // 创建Access Token（包含nonce用于ID Token）
        OAuth2AccessToken token = ticketService.createAccessTokenWithNonce(
            authCode.getUserId(),
            clientId,
            authCode.getScope(),
            authCode.getTgtId(),
            authCode.getNonce()  // 传递nonce到ID Token
        );

        log.info("OAuth2 Token生成成功: tokenId={}, userId={}, hasIdToken={}",
            token.getTokenId(), authCode.getUserId(), token.getIdToken() != null);
        return token;
    }

    @Override
    public OAuth2AccessToken refreshToken(String refreshToken, String clientId, String clientSecret) {
        // 验证客户端
        SsoAppVo app = validateClient(clientId, clientSecret);
        if (app == null) {
            throw new ServiceException("无效的client_id或client_secret");
        }
        return refreshTokenVerified(refreshToken, app);
    }

    @Override
    public OAuth2AccessToken refreshTokenVerified(String refreshToken, SsoAppVo app) {
        // 刷新Token
        OAuth2AccessToken token = ticketService.refreshAccessToken(refreshToken, app.getClientId());
        if (token == null) {
            throw new ServiceException("无效的refresh_token");
        }
        return token;
    }

    @Override
    public OAuth2AccessToken tokenByClientCredentials(String clientId, String clientSecret, String scope) {
        // TODO: 实现Client Credentials授权
        throw new ServiceException("暂不支持client_credentials授权模式");
    }

    @Override
    public Map<String, Object> getUserInfo(String token) {
        OAuth2AccessToken accessToken = ticketService.validateAccessToken(token);
        if (accessToken == null) {
            throw new ServiceException("无效的access_token");
        }

        // 获取用户信息
        SysUserVo user = sysUserService.selectUserById(accessToken.getUserId());
        if (user == null) {
            throw new ServiceException("用户不存在");
        }

        Map<String, Object> userInfo = new HashMap<>();

        // ===== OIDC 标准 Claims (OpenID Connect Core 1.0 Section 5.1) =====

        // 必填：用户唯一标识
        userInfo.put("sub", user.getUserId());

        // 推荐字段
        userInfo.put("name", user.getNickName());           // 完整显示名称（用昵称更友好）
        userInfo.put("preferred_username", user.getUserName()); // 首选用户名
        userInfo.put("nickname", user.getNickName());       // 昵称
        userInfo.put("email", user.getEmail());             // 邮箱
        userInfo.put("email_verified", user.getEmail() != null); // 邮箱是否已验证
        userInfo.put("phone_number", user.getPhonenumber());    // 电话号码（OIDC 标准字段名）
        userInfo.put("phone_number_verified", user.getPhonenumber() != null); // 电话是否已验证

        // ===== 自定义扩展字段（业务需要） =====
        // 使用自定义命名空间前缀，避免与 OIDC 标准冲突
        userInfo.put("dept_id", user.getDeptId());
        userInfo.put("dept_name", user.getDeptName());
        userInfo.put("auth_level", accessToken.getAuthLevel());

        return userInfo;
    }

    @Override
    public void revokeToken(String token, String clientId, String clientSecret) {
        // 验证客户端
        SsoAppVo app = validateClient(clientId, clientSecret);
        if (app == null) {
            throw new ServiceException("无效的client_id或client_secret");
        }
        revokeTokenVerified(token, app);
    }

    @Override
    public void revokeTokenVerified(String token, SsoAppVo app) {
        String clientId = app.getClientId();

        // ===== RFC 7009: 支持 Access Token 和 Refresh Token 撤销 =====
        // 尝试判断 Token 类型：
        // 1. JWT 格式以 "eyJ" 开头 -> Access Token
        // 2. 其他格式 -> 尝试两种撤销（先 Refresh Token，再 Access Token）

        boolean isJwtToken = token.startsWith("eyJ");

        if (isJwtToken) {
            // JWT 格式肯定是 Access Token
            ticketService.revokeAccessToken(token);
            log.info("OAuth2 JWT Access Token撤销成功: clientId={}, token={}", clientId, token.substring(0, 20) + "...");
        } else {
            // UUID 格式可能是 Refresh Token 或 Access Token
            // 先尝试作为 Refresh Token 撤销（检查是否存在于 Refresh Token 存储）
            String refreshTokenKey = "sso:oauth:refresh:" + token;
            boolean isRefreshToken = com.galaxy.common.redis.utils.RedisUtils.hasKey(refreshTokenKey);

            if (isRefreshToken) {
                // 撤销 Refresh Token（会同时撤销关联的 Access Token）
                ticketService.revokeRefreshToken(token, clientId);
                log.info("OAuth2 Refresh Token撤销成功: clientId={}", clientId);
            } else {
                // 尝试作为 Access Token 撤销
                ticketService.revokeAccessToken(token);
                log.info("OAuth2 UUID Access Token撤销成功: clientId={}", clientId);
            }
        }
    }

    @Override
    public OAuth2AccessToken validateAccessToken(String token) {
        return ticketService.validateAccessToken(token);
    }

    @Override
    public OAuth2AccessToken singleLogout(String token, String clientId, String clientSecret) {
        // 验证客户端
        SsoAppVo app = validateClient(clientId, clientSecret);
        if (app == null) {
            throw new ServiceException("无效的client_id或client_secret");
        }
        return singleLogoutVerified(token, app);
    }

    @Override
    public OAuth2AccessToken singleLogoutVerified(String token, SsoAppVo app) {
        // 获取 Access Token 信息（包含 tgtId）
        OAuth2AccessToken accessToken = ticketService.validateAccessToken(token);
        if (accessToken == null) {
            log.warn("OAuth2 单点退出失败: Token无效或已过期");
            return null;
        }

        String tgtId = accessToken.getTgtId();
        Long userId = accessToken.getUserId();
        String username = accessToken.getUsername();
        String clientId = app.getClientId();
        Long initiatorAppId = app.getId();

        // 1. 撤销发起方的 Access Token
        ticketService.revokeAccessToken(token);
        log.info("OAuth2 Token撤销成功: tokenId={}, clientId={}", accessToken.getTokenId(), clientId);

        // 2. 全局退出：销毁TGT并通知其他应用
        com.galaxy.sso.domain.vo.LogoutResult logoutResult = null;
        if (StrUtil.isNotBlank(tgtId) && ticketService.isValidTgt(tgtId)) {
            logoutResult = ssoLogoutService.logoutFromApp(tgtId, initiatorAppId, clientId);
        }

        // 3. 记录OAuth2退出日志
        ssoAuthLogService.logLogoutOAuth2(accessToken, app);

        log.info("OAuth2 全局退出完成: clientId={}, userId={}, username={}, tgtId={}, notifiedApps={}",
            clientId, userId, username, tgtId,
            logoutResult != null && logoutResult.getNotifiedApps() != null ? logoutResult.getNotifiedApps().size() : 0);

        return accessToken;
    }

    @Override
    public void singleLogoutByToken(String token) {
        // 获取 Access Token 信息
        OAuth2AccessToken accessToken = ticketService.validateAccessToken(token);
        if (accessToken == null) {
            log.warn("OAuth2 单点退出失败: Token无效或已过期");
            return;
        }

        String tgtId = accessToken.getTgtId();
        Long userId = accessToken.getUserId();
        String tokenId = accessToken.getTokenId();
        String clientId = accessToken.getClientId();

        // 通过 clientId 获取 app 信息（用于日志记录）
        SsoAppVo app = null;
        if (StrUtil.isNotBlank(clientId)) {
            app = ssoAppService.queryByClientId(clientId);
        }

        // 1. 撤销 Access Token
        ticketService.revokeAccessToken(token);
        log.info("OAuth2 Token撤销成功: tokenId={}", tokenId);

        // 2. 全局退出：销毁TGT并通知所有应用
        com.galaxy.sso.domain.vo.LogoutResult logoutResult = null;
        if (StrUtil.isNotBlank(tgtId) && ticketService.isValidTgt(tgtId)) {
            logoutResult = ssoLogoutService.logoutFromCenter(tgtId);
        }

        // 3. 记录OAuth2退出日志
        ssoAuthLogService.logLogoutOAuth2(accessToken, app);

        log.info("OAuth2 全局退出完成: tokenId={}, userId={}, tgtId={}, notifiedApps={}",
            tokenId, userId, tgtId,
            logoutResult != null && logoutResult.getNotifiedApps() != null ? logoutResult.getNotifiedApps().size() : 0);
    }

    @Override
    public SsoAppVo validateClient(String clientId, String clientSecret) {
        SsoAppVo app = ssoAppService.queryByClientId(clientId);
        if (app == null) {
            return null;
        }

        // 如果提供了clientSecret，验证密钥
        if (StrUtil.isNotBlank(clientSecret) && !clientSecret.equals(app.getClientSecret())) {
            return null;
        }

        // 检查应用状态
        if (!"0".equals(app.getStatus())) {
            return null;
        }

        return app;
    }

    @Override
    public boolean validateRedirectUri(String clientId, String redirectUri) {
        if (StrUtil.isBlank(redirectUri)) {
            return false;
        }

        // 获取应用信息以获取appCode
        SsoAppVo app = ssoAppService.queryByClientId(clientId);
        String appCode = app != null ? app.getAppCode() : null;

        // 使用ServiceUrlValidator进行安全验证
        ValidationResult result = serviceUrlValidator.validate(redirectUri, appCode);

        if (!result.isValid()) {
            log.warn("Redirect URI验证失败: redirectUri={}, clientId={}, reason={}",
                redirectUri, clientId, result.getErrorMessage());
            return false;
        }

        return true;
    }

    @Override
    public Map<String, Object> getDiscoveryDocument() {
        String issuer = oauth2Properties.getIssuer();

        Map<String, Object> discovery = new HashMap<>();
        // 标准端点
        discovery.put("issuer", issuer);
        discovery.put("authorization_endpoint", issuer + "/oauth2/authorize");
        discovery.put("token_endpoint", issuer + "/oauth2/token");
        discovery.put("userinfo_endpoint", issuer + "/oauth2/userinfo");
        discovery.put("revocation_endpoint", issuer + "/oauth2/revoke");
        discovery.put("end_session_endpoint", issuer + "/oauth2/end_session");
        discovery.put("jwks_uri", issuer + "/oauth2/jwks");

        // 响应类型支持（OIDC需要id_token）
        discovery.put("response_types_supported", List.of("code", "id_token", "code id_token"));

        // 授权类型支持
        discovery.put("grant_types_supported", List.of("authorization_code", "refresh_token"));

        // 主体类型
        discovery.put("subject_types_supported", List.of("public"));

        // ID Token签名算法
        discovery.put("id_token_signing_alg_values_supported", List.of("RS256"));

        // Token端点认证方法
        discovery.put("token_endpoint_auth_methods_supported", List.of("client_secret_basic", "client_secret_post"));

        // Claims支持
        discovery.put("claims_supported", List.of("sub", "name", "preferred_username", "email", "phone_number", "dept_id"));

        // 支持的Scope
        discovery.put("scopes_supported", List.of("openid", "profile", "email"));

        // 代码挑战方法（PKCE支持，可选）
        discovery.put("code_challenge_methods_supported", List.of("S256"));

        return discovery;
    }

    // ========== OAuth2Service 接口实现（Controller需要的方法） ==========

    @Override
    public boolean isValidTgt(String tgtId) {
        return ticketService.isValidTgt(tgtId);
    }

    @Override
    public boolean needConsent(String clientId, String tgtId, String scope) {
        // 检查是否启用授权确认机制
        if (!Boolean.TRUE.equals(ssoSecurityProperties.getEnableConsent())) {
            return false;
        }

        // 获取用户ID
        Long userId = getUserIdByTgt(tgtId);
        if (userId == null) {
            return false;
        }

        // 检查用户是否已授权过该客户端
        boolean hasConsented = ssoUserConsentService.hasConsented(userId, clientId, scope);
        if (hasConsented) {
            log.debug("用户已授权过该客户端，无需再次确认: userId={}, clientId={}", userId, clientId);
            return false;
        }

        log.debug("用户首次授权该客户端，需要确认: userId={}, clientId={}", userId, clientId);
        return true;
    }

    @Override
    public Long getUserIdByTgt(String tgtId) {
        if (StrUtil.isBlank(tgtId) || !ticketService.isValidTgt(tgtId)) {
            return null;
        }
        TicketGrantingTicket tgt = ticketService.getTgt(tgtId);
        return tgt != null ? tgt.getUserId() : null;
    }

    @Override
    public String generateAuthorizationCode(String clientId, String redirectUri, String scope, Long userId) {
        SsoAppVo app = ssoAppService.queryByClientId(clientId);
        if (app == null) {
            throw new ServiceException("无效的client_id");
        }

        // 获取用户当前有效的最新TGT
        TicketGrantingTicket tgt = ticketService.getLatestTgtByUserId(userId);
        String tgtId = tgt != null ? tgt.getId() : null;

        if (tgtId == null) {
            log.warn("生成OAuth2授权码时用户没有有效的TGT: userId={}, clientId={}", userId, clientId);
            // 继续生成授权码，但不关联TGT（后续Token无法用于单点退出）
        }

        OAuth2AuthorizationCode authCode = ticketService.createAuthCode(
            userId, clientId, redirectUri, scope, null, null, tgtId
        );

        log.info("生成OAuth2授权码: code={}, userId={}, clientId={}, tgtId={}", authCode.getCode(), userId, clientId, tgtId);
        return authCode.getCode();
    }

    // ========== 私有辅助方法 ==========

    /**
     * 内部方法：检查是否需要授权确认
     */
    private boolean needConsentInternal(String clientId, String tgtId, String scope) {
        return needConsent(clientId, tgtId, scope);
    }

    @Override
    public String buildNotificationContent(TicketGrantingTicket tgt, SsoAppVo app,
                                           AppSessionInfo sessionInfo, String initiatorClientId) {
        Map<String, Object> notification = new HashMap<>();

        // ===== 事件基本信息 =====
        notification.put("event_type", "logout");
        notification.put("event_id", IdUtil.fastSimpleUUID());
        notification.put("event_time", LocalDateTime.now().atZone(ZoneOffset.UTC).format(ISO_FORMATTER));

        // ===== SSO服务器信息 =====
        String issuer = oauth2Properties.getIssuer();
        notification.put("issuer", issuer);

        // ===== 会话信息 =====
        notification.put("session_id", tgt.getId());
        notification.put("session_index", sessionInfo != null ? sessionInfo.getSessionId() : null);

        // ===== 用户信息 =====
        notification.put("user_id", tgt.getUserId());
        notification.put("username", tgt.getUsername());
        if (StrUtil.isNotBlank(tgt.getRealName())) {
            notification.put("real_name", tgt.getRealName());
        }

        // ===== 退出来源信息 =====
        notification.put("initiator_client_id", initiatorClientId);
        notification.put("logout_reason", "user_logout");

        // ===== 签名算法标识 =====
        notification.put("signature_algorithm", SIGNATURE_ALGORITHM);

        return JSONUtil.toJsonStr(notification);
    }

    @Override
    public boolean sendNotification(SsoAppVo app, String content) {
        if (app == null || StrUtil.isBlank(app.getLogoutUrl())) {
            log.warn("OAuth2退出通知失败：应用未配置logoutUrl, appId={}", app != null ? app.getId() : null);
            return false;
        }

        // 生成签名（HMAC-SHA256）
        String signature = generateSignature(content, app.getClientSecret());
        String timestamp = String.valueOf(System.currentTimeMillis());

        // 解析JSON获取session_id用于请求头
        String sessionId = extractSessionId(content);

        // 构建请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Sso-Event-Type", "logout");
        headers.set("X-Sso-Signature", signature);
        headers.set("X-Sso-Signature-Algorithm", SIGNATURE_ALGORITHM);
        headers.set("X-Sso-Session-Id", sessionId);
        headers.set("X-Sso-Timestamp", timestamp);
        headers.set("X-Sso-App-Id", String.valueOf(app.getId()));

        HttpEntity<String> entity = new HttpEntity<>(content, headers);

        try {
            restTemplate.postForEntity(app.getLogoutUrl(), entity, String.class);
            log.info("OAuth2退出通知发送成功: appId={}, appName={}, logoutUrl={}, clientId={}",
                    app.getId(), app.getAppName(), app.getLogoutUrl(), app.getClientId());
            return true;
        } catch (Exception e) {
            log.error("OAuth2退出通知发送失败: appId={}, appName={}, logoutUrl={}, error={}",
                    app.getId(), app.getAppName(), app.getLogoutUrl(), e.getMessage());
            return false;
        }
    }

    /**
     * 生成签名（HMAC-SHA256）
     */
    private String generateSignature(String payload, String secret) {
        if (StrUtil.isBlank(payload) || StrUtil.isBlank(secret)) {
            return "";
        }
        return SecureUtil.hmacSha256(secret).digestHex(payload);
    }

    /**
     * 从JSON内容中提取session_id
     */
    private String extractSessionId(String content) {
        try {
            Map<String, Object> map = JSONUtil.toBean(content, Map.class);
            Object sessionId = map.get("session_id");
            return sessionId != null ? String.valueOf(sessionId) : "";
        } catch (Exception e) {
            log.warn("解析JSON获取session_id失败: {}", e.getMessage());
            return "";
        }
    }
}
package com.galaxy.sso.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.redis.utils.RedisUtils;
import com.galaxy.common.core.utils.thread.ThreadPoolUtil;
import com.galaxy.sso.config.CasProperties;
import com.galaxy.sso.config.OAuth2Properties;
import com.galaxy.sso.constant.SsoConstants;
import com.galaxy.sso.domain.bo.SsoAppBo;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.ticket.OAuth2AuthorizationCode;
import com.galaxy.sso.domain.ticket.ProxyGrantingTicket;
import com.galaxy.sso.domain.ticket.ProxyTicket;
import com.galaxy.sso.domain.ticket.ServiceTicket;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.CasValidationResult;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.dto.RequestInfo;
import com.galaxy.sso.enums.AuthLevel;
import com.galaxy.sso.enums.ProtocolType;
import com.galaxy.sso.service.AppSessionTracker;
import com.galaxy.sso.service.ISsoAppService;
import com.galaxy.sso.service.ISsoAuthLogService;
import com.galaxy.sso.service.JwtTokenService;
import com.galaxy.sso.service.TicketService;
import com.galaxy.system.domain.vo.SysUserVo;
import com.galaxy.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Ticket管理服务实现
 *
 * @author galaxy
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class TicketServiceImpl implements TicketService {

    private final CasProperties casProperties;
    private final OAuth2Properties oauth2Properties;
    private final ISsoAppService ssoAppService;
    private final ISsoAuthLogService authLogService;
    private final RestTemplate restTemplate;
    private final JwtTokenService jwtTokenService;
    private final SysUserMapper sysUserMapper;
    private final AppSessionTracker appSessionTracker;

    // ========== TGT相关方法 ==========

    @Override
    public TicketGrantingTicket createTgt(LoginUser loginUser, String authLevel) {
        String tgtId = SsoConstants.TGT_PREFIX + IdUtil.fastSimpleUUID();

        TicketGrantingTicket tgt = new TicketGrantingTicket();
        tgt.setId(tgtId);
        tgt.setUserId(loginUser.getUserId());
        tgt.setUsername(loginUser.getUsername());
        tgt.setUserType(loginUser.getUserType());
        tgt.setRealName(loginUser.getNickname());
        tgt.setDeptId(loginUser.getDeptId());
        tgt.setDeptName(loginUser.getDeptName());
        tgt.setAuthLevel(authLevel);
        tgt.setCreateTime(LocalDateTime.now());
        tgt.setLastAccessTime(LocalDateTime.now());
        tgt.setExpireTime(LocalDateTime.now().plusSeconds(casProperties.getTgtExpire()));
        tgt.setServiceTickets(new HashSet<>());
        tgt.setAuthMethods(new HashSet<>());

        // 存储TGT
        String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgtId;
        RedisUtils.setCacheObject(tgtKey, tgt, Duration.ofSeconds(casProperties.getTgtExpire()));

        // 存储用户-TGT关联（用于销毁用户所有会话）
        String userTgtKey = SsoConstants.USER_TGT_KEY_PREFIX + loginUser.getUserId();
        RedisUtils.addCacheSet(userTgtKey, tgtId);

        log.info("创建TGT成功: tgtId={}, userId={}", tgtId, loginUser.getUserId());
        return tgt;
    }

    @Override
    public TicketGrantingTicket getTgt(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            return null;
        }
        String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgtId;
        return RedisUtils.getCacheObject(tgtKey);
    }

    @Override
    public boolean isValidTgt(String tgtId) {
        TicketGrantingTicket tgt = getTgt(tgtId);
        return tgt != null && !tgt.isExpired();
    }

    @Override
    public void updateTgtLastAccess(String tgtId) {
        TicketGrantingTicket tgt = getTgt(tgtId);
        if (tgt != null) {
            tgt.setLastAccessTime(LocalDateTime.now());
            String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgtId;
            RedisUtils.setCacheObject(tgtKey, tgt, Duration.ofSeconds(casProperties.getTgtExpire()));
        }
    }

    @Override
    public void updateTgt(TicketGrantingTicket tgt) {
        if (tgt == null || StrUtil.isBlank(tgt.getId())) {
            return;
        }
        String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgt.getId();
        RedisUtils.setCacheObject(tgtKey, tgt, Duration.ofSeconds(casProperties.getTgtExpire()));
    }

    // ========== ST相关方法 ==========

    @Override
    public ServiceTicket grantSt(String tgtId, String serviceUrl) {
        // 验证TGT
        TicketGrantingTicket tgt = getTgt(tgtId);
        if (tgt == null || tgt.isExpired()) {
            log.warn("TGT无效或已过期: tgtId={}", tgtId);
            return null;
        }

        // 查询应用信息
        SsoAppVo app = getAppFromServiceUrl(serviceUrl);

        // 生成ST（使用全局配置）
        String stId = SsoConstants.ST_PREFIX + IdUtil.fastSimpleUUID();

        ServiceTicket st = new ServiceTicket();
        st.setId(stId);
        st.setTgtId(tgtId);
        st.setUserId(tgt.getUserId());
        st.setUsername(tgt.getUsername());
        st.setServiceUrl(serviceUrl);
        st.setCreateTime(LocalDateTime.now());
        st.setExpireTime(LocalDateTime.now().plusSeconds(casProperties.getStExpire()));
        st.setUsed(false);

        if (app != null) {
            st.setAppId(app.getId());
            st.setAppCode(app.getAppCode());
        }

        // 存储ST
        String stKey = SsoConstants.ST_KEY_PREFIX + stId;
        RedisUtils.setCacheObject(stKey, st, Duration.ofSeconds(casProperties.getStExpire()));

        // 更新TGT中的ST列表
        tgt.addServiceTicket(stId);
        String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgtId;
        RedisUtils.setCacheObject(tgtKey, tgt, Duration.ofSeconds(casProperties.getTgtExpire()));

        // 注册CAS会话追踪（用于退出通知）
        appSessionTracker.registerCasSession(tgtId, st);

        log.info("生成ST成功: stId={}, tgtId={}, serviceUrl={}", stId, tgtId, serviceUrl);
        return st;
    }

    @Override
    public CasValidationResult validateSt(String ticket, String serviceUrl) {
        long startTime = System.currentTimeMillis();
        CasValidationResult result = doValidateSt(ticket, serviceUrl);

        // 记录票据验证日志（异步）
        try {
            RequestInfo requestInfo = SsoAuthLogServiceImpl.extractRequestInfo();
            authLogService.logValidate(ticket, serviceUrl, result, ProtocolType.cas, requestInfo, startTime);
        } catch (Exception e) {
            log.warn("记录票据验证日志失败: {}", e.getMessage());
        }

        return result;
    }

    /**
     * 执行ST验证的核心逻辑
     */
    private CasValidationResult doValidateSt(String ticket, String serviceUrl) {
        if (StrUtil.isBlank(ticket) || StrUtil.isBlank(serviceUrl)) {
            return CasValidationResult.failure("INVALID_REQUEST", "ticket或service参数为空");
        }

        // 获取ST
        String stKey = SsoConstants.ST_KEY_PREFIX + ticket;
        ServiceTicket st = RedisUtils.getCacheObject(stKey);

        if (st == null) {
            return CasValidationResult.failure("INVALID_TICKET", "ticket不存在");
        }

        // 检查是否已过期
        if (st.isExpired()) {
            RedisUtils.deleteObject(stKey);
            return CasValidationResult.failure("INVALID_TICKET", "ticket已过期");
        }

        // 检查是否已使用
        if (st.getUsed()) {
            return CasValidationResult.failure("INVALID_TICKET", "ticket已被使用");
        }

        // 验证serviceUrl
        if (!validateServiceMatch(st.getServiceUrl(), serviceUrl)) {
            return CasValidationResult.failure("INVALID_SERVICE", "service不匹配");
        }

        // 标记ST为已使用
        st.setUsed(true);
        st.setUsedTime(LocalDateTime.now());
        RedisUtils.setCacheObject(stKey, st, Duration.ofSeconds(5)); // 保留5秒用于防止重复使用

        // 获取TGT信息
        TicketGrantingTicket tgt = getTgt(st.getTgtId());
        if (tgt == null) {
            return CasValidationResult.failure("INVALID_TICKET", "关联的TGT已失效");
        }

        // 从TGT移除该ST
        tgt.removeServiceTicket(ticket);
        String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgt.getId();
        RedisUtils.setCacheObject(tgtKey, tgt, Duration.ofSeconds(casProperties.getTgtExpire()));

        // 构建验证结果
        CasValidationResult result = CasValidationResult.success();
        result.setUserId(st.getUserId());
        result.setUsername(st.getUsername());
        result.setTgtId(st.getTgtId());  // 添加 TGT ID
        result.setRealName(tgt.getRealName());
        result.setDeptId(tgt.getDeptId());
        result.setDeptName(tgt.getDeptName());
        result.setAuthLevel(tgt.getAuthLevel());
        result.setAuthTime(st.getCreateTime());

        log.info("ST验证成功: ticket={}, userId={}, username={}", ticket, st.getUserId(), st.getUsername());
        return result;
    }

    // ========== TGT销毁方法 ==========

    @Override
    public void destroyTgt(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            return;
        }

        TicketGrantingTicket tgt = getTgt(tgtId);
        if (tgt == null) {
            return;
        }

        // 删除关联的所有ST
        Set<String> serviceTickets = tgt.getServiceTickets();
        if (serviceTickets != null && !serviceTickets.isEmpty()) {
            for (String stId : serviceTickets) {
                String stKey = SsoConstants.ST_KEY_PREFIX + stId;
                RedisUtils.deleteObject(stKey);
            }
        }

        // 销毁关联的所有PGT
        destroyAllPgtByTgt(tgtId);

        // 从用户-TGT关联中移除
        String userTgtKey = SsoConstants.USER_TGT_KEY_PREFIX + tgt.getUserId();
        RedisUtils.getClient().getSet(userTgtKey).remove(tgtId);

        // 删除TGT
        String tgtKey = SsoConstants.TGT_KEY_PREFIX + tgtId;
        RedisUtils.deleteObject(tgtKey);

        log.info("销毁TGT成功: tgtId={}, userId={}", tgtId, tgt.getUserId());
    }

    @Override
    public void destroyAllTgtByUserId(Long userId) {
        String userTgtKey = SsoConstants.USER_TGT_KEY_PREFIX + userId;
        Set<String> tgtIds = RedisUtils.getCacheSet(userTgtKey);

        if (tgtIds != null && !tgtIds.isEmpty()) {
            for (String tgtId : tgtIds) {
                destroyTgt(tgtId);
            }
        }

        // 删除用户-TGT关联Key
        RedisUtils.deleteObject(userTgtKey);

        log.info("销毁用户所有TGT成功: userId={}, count={}", userId, tgtIds != null ? tgtIds.size() : 0);
    }

    // ========== OAuth2授权码相关方法 ==========

    @Override
    public OAuth2AuthorizationCode createAuthCode(Long userId, String clientId, String redirectUri,
                                                   String scope, String state, String nonce, String tgtId) {
        String code = IdUtil.fastSimpleUUID();

        // 获取授权码有效期（秒）
        long codeExpireSeconds = oauth2Properties.getCodeExpire();

        OAuth2AuthorizationCode authCode = new OAuth2AuthorizationCode();
        authCode.setCode(code);
        authCode.setUserId(userId);
        authCode.setClientId(clientId);
        authCode.setRedirectUri(redirectUri);
        authCode.setScope(scope);
        authCode.setState(state);
        authCode.setNonce(nonce);
        authCode.setTgtId(tgtId);
        authCode.setCreateTime(LocalDateTime.now());
        authCode.setExpireTime(LocalDateTime.now().plusSeconds(codeExpireSeconds));
        authCode.setUsed(false);

        // 存储授权码
        String codeKey = SsoConstants.OAUTH_CODE_KEY_PREFIX + code;
        RedisUtils.setCacheObject(codeKey, authCode, Duration.ofSeconds(codeExpireSeconds));

        log.info("创建OAuth2授权码成功: code={}, userId={}, clientId={}, expireSeconds={}", code, userId, clientId, codeExpireSeconds);
        return authCode;
    }

    @Override
    public OAuth2AuthorizationCode validateAuthCode(String code, String clientId, String redirectUri) {
        if (StrUtil.isBlank(code)) {
            return null;
        }

        String codeKey = SsoConstants.OAUTH_CODE_KEY_PREFIX + code;
        OAuth2AuthorizationCode authCode = RedisUtils.getCacheObject(codeKey);

        if (authCode == null || authCode.isExpired() || authCode.getUsed()) {
            RedisUtils.deleteObject(codeKey);
            return null;
        }

        // 验证clientId和redirectUri
        if (!authCode.getClientId().equals(clientId) || !authCode.getRedirectUri().equals(redirectUri)) {
            return null;
        }

        // 标记为已使用
        authCode.setUsed(true);
        RedisUtils.setCacheObject(codeKey, authCode, Duration.ofSeconds(5));

        // 删除授权码
        RedisUtils.deleteObject(codeKey);

        return authCode;
    }

    // ========== OAuth2 Token相关方法 ==========

    @Override
    public OAuth2AccessToken createAccessToken(Long userId, String clientId, String scope, String tgtId) {
        // 获取TGT信息
        TicketGrantingTicket tgt = getTgt(tgtId);

        // 根据clientId查询应用信息（应用级配置优先）
        SsoAppVo app = ssoAppService.queryByClientId(clientId);

        // 获取用户信息（用于生成ID Token）
        SysUserVo user = sysUserMapper.selectVoById(userId);

        // 获取Token有效期：应用级配置优先 > 全局默认值
        long accessTokenExpireSeconds = oauth2Properties.getAccessTokenExpire();
        long refreshTokenExpireSeconds = oauth2Properties.getRefreshTokenExpire();
        long idTokenExpireSeconds = oauth2Properties.getIdTokenExpire();

        if (app != null) {
            if (app.getAccessTokenExpire() != null && app.getAccessTokenExpire() > 0) {
                accessTokenExpireSeconds = app.getAccessTokenExpire();
                log.debug("使用应用级Access Token有效期: clientId={}, accessTokenExpire={}秒", clientId, accessTokenExpireSeconds);
            }
            if (app.getRefreshTokenExpire() != null && app.getRefreshTokenExpire() > 0) {
                refreshTokenExpireSeconds = app.getRefreshTokenExpire();
                log.debug("使用应用级Refresh Token有效期: clientId={}, refreshTokenExpire={}秒", clientId, refreshTokenExpireSeconds);
            }
        }

        // 判断是否使用JWT格式Token
        boolean useJwtToken = Boolean.TRUE.equals(oauth2Properties.getJwtTokenEnabled()) &&
                             Boolean.TRUE.equals(oauth2Properties.getOidcEnabled());

        // 获取认证时间
        Long authTime = tgt != null ?
            tgt.getCreateTime().atZone(ZoneId.systemDefault()).toEpochSecond() :
            System.currentTimeMillis() / 1000;

        // 获取username
        String username = tgt != null && StrUtil.isNotBlank(tgt.getUsername()) ?
            tgt.getUsername() : (user != null ? user.getUserName() : null);

        if (useJwtToken) {
            // ===== JWT 格式 Token（OIDC 标准） =====
            OAuth2AccessToken token = jwtTokenService.generateTokenBundle(
                userId, clientId, scope, tgtId, user, null, authTime,
                accessTokenExpireSeconds, idTokenExpireSeconds, app
            );

            // 设置额外字段
            token.setAuthLevel(tgt != null ? tgt.getAuthLevel() : AuthLevel.L1.getCode());
            if (tgt != null && StrUtil.isNotBlank(tgt.getUsername())) {
                token.setUsername(tgt.getUsername());
            }

            // 存储Access Token（用于撤销和验证）
            String tokenKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + token.getAccessToken();
            RedisUtils.setCacheObject(tokenKey, token, Duration.ofSeconds(accessTokenExpireSeconds));

            // 存储 tokenId 到 Token 的映射（用于快速查找）
            String tokenIdKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + "id:" + token.getTokenId();
            RedisUtils.setCacheObject(tokenIdKey, token.getAccessToken(), Duration.ofSeconds(accessTokenExpireSeconds));

            // 存储Refresh Token（关联到Access Token）
            String refreshTokenKey = SsoConstants.OAUTH_REFRESH_TOKEN_KEY_PREFIX + token.getRefreshToken();
            Map<String, Object> refreshData = new HashMap<>();
            refreshData.put("tokenId", token.getTokenId());
            refreshData.put("userId", userId);
            refreshData.put("clientId", clientId);
            refreshData.put("scope", scope);
            refreshData.put("tgtId", tgtId);
            refreshData.put("accessToken", token.getAccessToken());
            refreshData.put("accessTokenExpireSeconds", accessTokenExpireSeconds);
            refreshData.put("refreshTokenExpireSeconds", refreshTokenExpireSeconds);
            refreshData.put("createTime", LocalDateTime.now().toString());
            if (StrUtil.isNotBlank(username)) {
                refreshData.put("username", username);
            }
            RedisUtils.setCacheObject(refreshTokenKey, refreshData, Duration.ofSeconds(refreshTokenExpireSeconds));

            // 注册OAuth2会话追踪（用于退出通知）
            if (app != null) {
                appSessionTracker.registerOAuth2Session(tgtId, token, app.getId(), app.getAppCode());
            }

            log.info("创建JWT Access Token成功: tokenId={}, userId={}, clientId={}, hasIdToken={}",
                token.getTokenId(), userId, clientId, token.getIdToken() != null);
            return token;

        } else {
            // ===== UUID 格式 Token（纯 OAuth2） =====
            String tokenId = IdUtil.fastSimpleUUID();
            String accessToken = IdUtil.fastSimpleUUID();
            String refreshToken = IdUtil.fastSimpleUUID();

            OAuth2AccessToken token = new OAuth2AccessToken();
            token.setTokenId(tokenId);
            token.setAccessToken(accessToken);
            token.setRefreshToken(refreshToken);
            token.setUserId(userId);
            token.setClientId(clientId);
            token.setScope(scope);
            token.setExpiresIn(accessTokenExpireSeconds);
            token.setAuthLevel(tgt != null ? tgt.getAuthLevel() : AuthLevel.L1.getCode());
            token.setTgtId(tgtId);
            token.setCreateTime(LocalDateTime.now());
            token.setExpireTime(LocalDateTime.now().plusSeconds(accessTokenExpireSeconds));
            if (StrUtil.isNotBlank(username)) {
                token.setUsername(username);
            }
            if (app != null) {
                token.setAppId(app.getId());
            }

            // 存储Access Token
            String tokenKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + accessToken;
            RedisUtils.setCacheObject(tokenKey, token, Duration.ofSeconds(accessTokenExpireSeconds));

            // 存储Refresh Token
            String refreshTokenKey = SsoConstants.OAUTH_REFRESH_TOKEN_KEY_PREFIX + refreshToken;
            Map<String, Object> refreshData = new HashMap<>();
            refreshData.put("tokenId", tokenId);
            refreshData.put("userId", userId);
            refreshData.put("clientId", clientId);
            refreshData.put("scope", scope);
            refreshData.put("tgtId", tgtId);
            refreshData.put("accessTokenExpireSeconds", accessTokenExpireSeconds);
            refreshData.put("refreshTokenExpireSeconds", refreshTokenExpireSeconds);
            refreshData.put("createTime", LocalDateTime.now().toString());
            if (StrUtil.isNotBlank(username)) {
                refreshData.put("username", username);
            }
            RedisUtils.setCacheObject(refreshTokenKey, refreshData, Duration.ofSeconds(refreshTokenExpireSeconds));

            // 存储tokenId到refreshToken的映射
            String tokenRefreshKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + tokenId + ":refresh";
            RedisUtils.setCacheObject(tokenRefreshKey, refreshToken, Duration.ofSeconds(refreshTokenExpireSeconds));

            // 注册OAuth2会话追踪（用于退出通知）
            if (app != null) {
                appSessionTracker.registerOAuth2Session(tgtId, token, app.getId(), app.getAppCode());
            }

            log.info("创建UUID Access Token成功: tokenId={}, userId={}, clientId={}", tokenId, userId, clientId);
            return token;
        }
    }

    @Override
    public OAuth2AccessToken createAccessTokenWithNonce(Long userId, String clientId, String scope, String tgtId, String nonce) {
        // 获取TGT信息
        TicketGrantingTicket tgt = getTgt(tgtId);

        // 根据clientId查询应用信息
        SsoAppVo app = ssoAppService.queryByClientId(clientId);

        // 获取用户信息（用于生成ID Token）
        SysUserVo user = sysUserMapper.selectVoById(userId);

        // 获取Token有效期
        long accessTokenExpireSeconds = oauth2Properties.getAccessTokenExpire();
        long refreshTokenExpireSeconds = oauth2Properties.getRefreshTokenExpire();
        long idTokenExpireSeconds = oauth2Properties.getIdTokenExpire();

        if (app != null) {
            if (app.getAccessTokenExpire() != null && app.getAccessTokenExpire() > 0) {
                accessTokenExpireSeconds = app.getAccessTokenExpire();
            }
            if (app.getRefreshTokenExpire() != null && app.getRefreshTokenExpire() > 0) {
                refreshTokenExpireSeconds = app.getRefreshTokenExpire();
            }
        }

        // 获取认证时间
        Long authTime = tgt != null ?
            tgt.getCreateTime().atZone(ZoneId.systemDefault()).toEpochSecond() :
            System.currentTimeMillis() / 1000;

        // 获取username
        String username = tgt != null && StrUtil.isNotBlank(tgt.getUsername()) ?
            tgt.getUsername() : (user != null ? user.getUserName() : null);

        // 使用JWT格式生成Token（OIDC标准）
        OAuth2AccessToken token = jwtTokenService.generateTokenBundle(
            userId, clientId, scope, tgtId, user, nonce, authTime,
            accessTokenExpireSeconds, idTokenExpireSeconds, app
        );

        // 设置额外字段
        token.setAuthLevel(tgt != null ? tgt.getAuthLevel() : AuthLevel.L1.getCode());
        if (StrUtil.isNotBlank(username)) {
            token.setUsername(username);
        }

        // 存储Access Token
        String tokenKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + token.getAccessToken();
        RedisUtils.setCacheObject(tokenKey, token, Duration.ofSeconds(accessTokenExpireSeconds));

        // 存储 tokenId 到 Token 的映射
        String tokenIdKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + "id:" + token.getTokenId();
        RedisUtils.setCacheObject(tokenIdKey, token.getAccessToken(), Duration.ofSeconds(accessTokenExpireSeconds));

        // 存储Refresh Token
        String refreshTokenKey = SsoConstants.OAUTH_REFRESH_TOKEN_KEY_PREFIX + token.getRefreshToken();
        Map<String, Object> refreshData = new HashMap<>();
        refreshData.put("tokenId", token.getTokenId());
        refreshData.put("userId", userId);
        refreshData.put("clientId", clientId);
        refreshData.put("scope", scope);
        refreshData.put("tgtId", tgtId);
        refreshData.put("accessToken", token.getAccessToken());
        refreshData.put("accessTokenExpireSeconds", accessTokenExpireSeconds);
        refreshData.put("refreshTokenExpireSeconds", refreshTokenExpireSeconds);
        refreshData.put("createTime", LocalDateTime.now().toString());
        if (StrUtil.isNotBlank(username)) {
            refreshData.put("username", username);
        }
        RedisUtils.setCacheObject(refreshTokenKey, refreshData, Duration.ofSeconds(refreshTokenExpireSeconds));

        // 注册OAuth2会话追踪（用于退出通知）
        if (app != null) {
            appSessionTracker.registerOAuth2Session(tgtId, token, app.getId(), app.getAppCode());
        }

        log.info("创建JWT Access Token（含nonce）成功: tokenId={}, userId={}, clientId={}, nonce={}",
            token.getTokenId(), userId, clientId, nonce);
        return token;
    }

    @Override
    public OAuth2AccessToken refreshAccessToken(String refreshToken, String clientId) {
        if (StrUtil.isBlank(refreshToken) || StrUtil.isBlank(clientId)) {
            log.warn("refreshAccessToken参数为空");
            return null;
        }

        // 获取Refresh Token数据
        String refreshTokenKey = SsoConstants.OAUTH_REFRESH_TOKEN_KEY_PREFIX + refreshToken;
        Map<String, Object> refreshData = RedisUtils.getCacheObject(refreshTokenKey);

        if (refreshData == null) {
            log.warn("Refresh Token不存在或已过期: refreshToken={}", refreshToken);
            return null;
        }

        // 验证clientId
        String storedClientId = (String) refreshData.get("clientId");
        if (!clientId.equals(storedClientId)) {
            log.warn("Refresh Token的clientId不匹配: expected={}, actual={}", storedClientId, clientId);
            return null;
        }

        // ===== 优先检查撤销黑名单（安全边界） =====
        String revokedRefreshKey = SsoConstants.OAUTH_TOKEN_REVOKED_KEY_PREFIX + "refresh:" + refreshToken;
        if (RedisUtils.hasKey(revokedRefreshKey)) {
            log.warn("Refresh Token已在撤销黑名单中，拒绝刷新: refreshToken={}", refreshToken.substring(0, 20) + "...");
            return null;
        }

        // ===== 防止并发重复刷新 =====
        // 检查是否已被标记为"正在刷新"
        String refreshingKey = SsoConstants.OAUTH_REFRESH_TOKEN_KEY_PREFIX + "refreshing:" + refreshToken;
        if (RedisUtils.hasKey(refreshingKey)) {
            log.warn("Refresh Token正在刷新中，拒绝重复请求: refreshToken={}", refreshToken);
            return null;
        }

        // 获取关联数据
        Long userId = (Long) refreshData.get("userId");
        String scope = (String) refreshData.get("scope");
        String tgtId = (String) refreshData.get("tgtId");
        Long accessTokenExpireSeconds = refreshData.get("accessTokenExpireSeconds") != null ?
            (Long) refreshData.get("accessTokenExpireSeconds") : oauth2Properties.getAccessTokenExpire();
        Long refreshTokenExpireSeconds = refreshData.get("refreshTokenExpireSeconds") != null ?
            (Long) refreshData.get("refreshTokenExpireSeconds") : oauth2Properties.getRefreshTokenExpire();

        // 检查TGT是否仍然有效（如果有的话）
        if (StrUtil.isNotBlank(tgtId) && !isValidTgt(tgtId)) {
            log.warn("关联的TGT已失效: tgtId={}", tgtId);
            // TGT失效不影响Token刷新，只是authLevel可能降级
            tgtId = null;
        }

        // ===== 先标记为"正在刷新"，防止并发 =====
        // 设置短暂的有效期（30秒），防止死锁
        RedisUtils.setCacheObject(refreshingKey, LocalDateTime.now().toString(), Duration.ofSeconds(30));

        try {
            // ===== 先生成新 Token，成功后再删除旧 Refresh Token =====
            OAuth2AccessToken newToken = createAccessToken(userId, clientId, scope, tgtId);

            if (newToken == null) {
                // 生成失败，恢复状态
                log.error("刷新Token失败：新Token生成失败，恢复旧Refresh Token状态: refreshToken={}", refreshToken);
                RedisUtils.deleteObject(refreshingKey);
                return null;
            }

            // ===== 新 Token 生成成功，现在可以安全删除旧 Refresh Token =====
            RedisUtils.deleteObject(refreshTokenKey);
            RedisUtils.deleteObject(refreshingKey);

            // 将旧的 Refresh Token 加入撤销黑名单（防止旧 Token 被再次使用）
            RedisUtils.setCacheObject(revokedRefreshKey, LocalDateTime.now().toString(), Duration.ofSeconds(refreshTokenExpireSeconds));

            log.info("刷新Access Token成功: oldRefreshToken={}, newTokenId={}, userId={}, newRefreshToken={}",
                refreshToken, newToken.getTokenId(), userId, newToken.getRefreshToken());
            return newToken;

        } catch (Exception e) {
            // 异常情况下恢复状态
            log.error("刷新Token异常，恢复旧Refresh Token状态: refreshToken={}, error={}", refreshToken, e.getMessage());
            RedisUtils.deleteObject(refreshingKey);
            throw e;
        }
    }

    @Override
    public OAuth2AccessToken validateAccessToken(String token) {
        if (StrUtil.isBlank(token)) {
            return null;
        }

        // ===== 优先检查撤销黑名单（安全边界） =====
        // 无论 JWT 还是 UUID Token，都必须先检查是否已被撤销
        String revokedKey = SsoConstants.OAUTH_TOKEN_REVOKED_KEY_PREFIX + token;
        if (RedisUtils.hasKey(revokedKey)) {
            log.warn("Token已在撤销黑名单中: token={}", token.substring(0, Math.min(20, token.length())) + "...");
            return null;
        }

        // 判断是否为JWT格式（JWT以eyJ开头，Base64编码的JSON）
        boolean isJwtToken = token.startsWith("eyJ");

        if (isJwtToken && Boolean.TRUE.equals(oauth2Properties.getJwtTokenEnabled())) {
            // ===== JWT Token 验证 =====
            // 1. 先验证JWT签名和过期时间
            Map<String, Object> claims = jwtTokenService.validateJwt(token);
            if (claims == null) {
                log.warn("JWT Token验证失败: token={}", token.substring(0, 20) + "...");
                return null;
            }

            // 2. 从Redis获取存储的Token信息（用于获取额外字段如authLevel）
            String tokenKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + token;
            OAuth2AccessToken accessToken = RedisUtils.getCacheObject(tokenKey);

            if (accessToken != null) {
                // 检查是否已撤销（双重检查，黑名单已在上面的优先检查中处理）
                if (accessToken.isRevoked()) {
                    log.warn("JWT Token已撤销: tokenId={}", accessToken.getTokenId());
                    return null;
                }
                return accessToken;
            }

            // 3. 如果Redis中没有Token记录，从JWT Claims构建Token对象
            // 注意：这里需要检查撤销黑名单中的tokenId（防止通过JWT Claims绕过）
            String tokenId = (String) claims.get("jti");
            if (tokenId != null) {
                String tokenIdRevokedKey = SsoConstants.OAUTH_TOKEN_REVOKED_KEY_PREFIX + "tid:" + tokenId;
                if (RedisUtils.hasKey(tokenIdRevokedKey)) {
                    log.warn("Token的tokenId已在撤销黑名单中: tokenId={}", tokenId);
                    return null;
                }
            }

            Long userId = Long.parseLong(claims.get("sub").toString());
            String clientId = (String) claims.get("client_id");
            String scope = (String) claims.get("scope");
            String tgtId = (String) claims.get("tgt_id");
            String username = (String) claims.get("username");

            OAuth2AccessToken jwtToken = new OAuth2AccessToken();
            jwtToken.setTokenId(tokenId);
            jwtToken.setAccessToken(token);
            jwtToken.setUserId(userId);
            jwtToken.setClientId(clientId);
            jwtToken.setScope(scope);
            jwtToken.setTgtId(tgtId);
            jwtToken.setUsername(username);
            jwtToken.setCreateTime(LocalDateTime.now());
            // 从JWT过期时间设置
            Object expObj = claims.get("exp");
            if (expObj instanceof Date) {
                jwtToken.setExpireTime(((Date) expObj).toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime());
            }

            log.debug("JWT Token验证成功（从Claims构建）: userId={}, clientId={}, tokenId={}", userId, clientId, tokenId);
            return jwtToken;

        } else {
            // ===== UUID Token 验证 =====
            String tokenKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + token;
            OAuth2AccessToken accessToken = RedisUtils.getCacheObject(tokenKey);

            if (accessToken == null || accessToken.isExpired() || accessToken.isRevoked()) {
                return null;
            }

            return accessToken;
        }
    }

    @Override
    public void revokeAccessToken(String token) {
        if (StrUtil.isBlank(token)) {
            return;
        }

        String tokenKey = SsoConstants.OAUTH_TOKEN_KEY_PREFIX + token;
        OAuth2AccessToken accessToken = RedisUtils.getCacheObject(tokenKey);

        // ===== 撤销黑名单机制 =====
        // 无论 Token 是否在 Redis 中存在，都将其加入撤销黑名单
        // 这样即使 JWT Token 从 Claims 构建，也能被正确撤销

        // 获取撤销黑名单有效期：使用 Refresh Token 有效期（更长，确保 Token 完全失效）
        long revokeExpireSeconds = oauth2Properties.getRefreshTokenExpire();

        // 将 Token 值加入撤销黑名单
        String revokedKey = SsoConstants.OAUTH_TOKEN_REVOKED_KEY_PREFIX + token;
        RedisUtils.setCacheObject(revokedKey, LocalDateTime.now().toString(), Duration.ofSeconds(revokeExpireSeconds));
        log.info("Token已加入撤销黑名单: token={}", token.substring(0, Math.min(20, token.length())) + "...");

        if (accessToken != null) {
            accessToken.setRevokeTime(LocalDateTime.now());
            RedisUtils.deleteObject(tokenKey);

            // 如果有 tokenId，也将其加入撤销黑名单（用于 JWT Claims 中的 jti 检查）
            if (StrUtil.isNotBlank(accessToken.getTokenId())) {
                String tokenIdRevokedKey = SsoConstants.OAUTH_TOKEN_REVOKED_KEY_PREFIX + "tid:" + accessToken.getTokenId();
                RedisUtils.setCacheObject(tokenIdRevokedKey, LocalDateTime.now().toString(), Duration.ofSeconds(revokeExpireSeconds));
                log.info("TokenId已加入撤销黑名单: tokenId={}", accessToken.getTokenId());
            }

            log.info("撤销OAuth2 Access Token成功: tokenId={}, userId={}", accessToken.getTokenId(), accessToken.getUserId());
        } else {
            // Token 不在 Redis 中（可能是 JWT Token），但已通过黑名单机制撤销
            log.info("Token不在Redis中，已通过黑名单机制撤销");
        }
    }

    @Override
    public void revokeRefreshToken(String refreshToken, String clientId) {
        if (StrUtil.isBlank(refreshToken)) {
            return;
        }

        String refreshTokenKey = SsoConstants.OAUTH_REFRESH_TOKEN_KEY_PREFIX + refreshToken;
        Map<String, Object> refreshData = RedisUtils.getCacheObject(refreshTokenKey);

        // 获取撤销黑名单有效期
        long revokeExpireSeconds = oauth2Properties.getRefreshTokenExpire();

        // 将 Refresh Token 加入撤销黑名单（防止再次使用）
        String revokedRefreshKey = SsoConstants.OAUTH_TOKEN_REVOKED_KEY_PREFIX + "refresh:" + refreshToken;
        RedisUtils.setCacheObject(revokedRefreshKey, LocalDateTime.now().toString(), Duration.ofSeconds(revokeExpireSeconds));
        log.info("Refresh Token已加入撤销黑名单: refreshToken={}", refreshToken.substring(0, 20) + "...");

        if (refreshData != null) {
            // 验证 clientId（可选，如果提供则验证）
            String storedClientId = (String) refreshData.get("clientId");
            if (clientId != null && !clientId.equals(storedClientId)) {
                log.warn("撤销Refresh Token时clientId不匹配: expected={}, actual={}", storedClientId, clientId);
                // 不阻止撤销，但记录警告
            }

            // 删除 Refresh Token
            RedisUtils.deleteObject(refreshTokenKey);

            // 同时撤销关联的 Access Token（如果存在）
            String accessToken = (String) refreshData.get("accessToken");
            if (StrUtil.isNotBlank(accessToken)) {
                revokeAccessToken(accessToken);
                log.info("同时撤销关联的Access Token: accessToken={}", accessToken.substring(0, 20) + "...");
            }

            Long userId = refreshData.get("userId") != null ? (Long) refreshData.get("userId") : null;
            log.info("撤销OAuth2 Refresh Token成功: clientId={}, userId={}", storedClientId, userId);
        } else {
            // Refresh Token 不在 Redis 中，但已通过黑名单机制撤销
            log.info("Refresh Token不在Redis中，已通过黑名单机制撤销");
        }
    }

    // ========== 辅助方法 ==========

    /**
     * 从serviceUrl中提取应用编码
     * 支持多种方式：
     * 1. URL查询参数中的appCode参数
     * 2. 匹配已注册应用的serviceUrlList
     */
    private SsoAppVo getAppFromServiceUrl(String serviceUrl) {
        if (StrUtil.isBlank(serviceUrl)) {
            return null;
        }

        // 方式2：匹配已注册应用的serviceUrlList
        // 查询所有应用，找到serviceUrl匹配的应用
        List<SsoAppVo> apps = ssoAppService.queryList(new SsoAppBo());
        for (SsoAppVo app : apps) {
            List<String> serviceUrls = app.getServiceUrlList();
            if (serviceUrls != null) {
                for (String registeredUrl : serviceUrls) {
                    // 检查serviceUrl是否匹配
                    if (serviceUrl.startsWith(registeredUrl) || serviceUrl.equals(registeredUrl)) {
                        return app;
                    }
                }
            }
        }

        log.debug("无法从serviceUrl提取appCode: {}", serviceUrl);
        return null;
    }

    /**
     * 验证service是否匹配
     * 处理URL编码问题：请求的service可能被编码，需要解码后比较
     */
    private boolean validateServiceMatch(String registeredService, String requestService) {
        if (StrUtil.isBlank(registeredService) || StrUtil.isBlank(requestService)) {
            return false;
        }

        // 对两个URL进行解码后再比较
        String decodedRegistered = decodeUrl(registeredService);
        String decodedRequest = decodeUrl(requestService);

        // 简化实现：允许前缀匹配
        return decodedRequest.startsWith(decodedRegistered) || decodedRegistered.equals(decodedRequest);
    }

    /**
     * URL解码
     */
    private String decodeUrl(String url) {
        try {
            return URLDecoder.decode(url, StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("URL解码失败: {}", url);
            return url;
        }
    }

    // ========== PGT相关方法 ==========

    @Override
    public ProxyGrantingTicket createPgt(String tgtId, String serviceUrl, String pgtUrl) {
        // 验证TGT有效性
        TicketGrantingTicket tgt = getTgt(tgtId);
        if (tgt == null || tgt.isExpired()) {
            log.warn("创建PGT失败：TGT无效或已过期: tgtId={}", tgtId);
            return null;
        }

        // 检查代理认证是否启用
        if (!Boolean.TRUE.equals(casProperties.getProxyEnabled())) {
            log.warn("创建PGT失败：代理认证未启用");
            return null;
        }

        // 生成PGT ID
        String pgtId = SsoConstants.PGT_PREFIX + IdUtil.fastSimpleUUID();
        // 生成PGTIOU（用于回调传递）
        String pgtIou = SsoConstants.PGT_IOU_PREFIX + IdUtil.fastSimpleUUID();

        // 查询应用信息
        SsoAppVo app = getAppFromServiceUrl(serviceUrl);

        // 创建PGT对象
        ProxyGrantingTicket pgt = new ProxyGrantingTicket();
        pgt.setId(pgtId);
        pgt.setPgtIou(pgtIou);
        pgt.setTgtId(tgtId);
        pgt.setUserId(tgt.getUserId());
        pgt.setUsername(tgt.getUsername());
        pgt.setServiceUrl(serviceUrl);
        pgt.setCreateTime(LocalDateTime.now());
        pgt.setLastAccessTime(LocalDateTime.now());
        pgt.setExpireTime(LocalDateTime.now().plusSeconds(casProperties.getPgtExpire()));
        pgt.setProxyTickets(new HashSet<>());

        if (app != null) {
            pgt.setAppId(app.getId());
            pgt.setAppCode(app.getAppCode());
        }

        // 存储PGT
        String pgtKey = SsoConstants.PGT_KEY_PREFIX + pgtId;
        RedisUtils.setCacheObject(pgtKey, pgt, Duration.ofSeconds(casProperties.getPgtExpire()));

        // 存储PGTIOU临时凭证（30秒，用于回调传递）
        String pgtIouKey = SsoConstants.PGT_IOU_KEY_PREFIX + pgtIou;
        Map<String, String> iouData = new HashMap<>();
        iouData.put("pgtId", pgtId);
        iouData.put("tgtId", tgtId);
        RedisUtils.setCacheObject(pgtIouKey, iouData, Duration.ofSeconds(casProperties.getPgtIouExpire()));

        // 存储TGT-PGT关联（用于TGT销毁时清理）
        String tgtPgtKey = SsoConstants.TGT_PGT_KEY_PREFIX + tgtId;
        RedisUtils.addCacheSet(tgtPgtKey, pgtId);

        log.info("创建PGT成功: pgtId={}, pgtIou={}, tgtId={}, serviceUrl={}", pgtId, pgtIou, tgtId, serviceUrl);

        // 异步发送PGT回调到pgtUrl
        if (StrUtil.isNotBlank(pgtUrl)) {
            sendPgtCallbackAsync(pgtUrl, pgtIou, pgtId);
        }

        return pgt;
    }

    /**
     * 异步发送PGT回调
     */
    private void sendPgtCallbackAsync(String pgtUrl, String pgtIou, String pgtId) {
        CompletableFuture.runAsync(() -> {
            try {
                // 构建回调URL：pgtUrl?pgtIou=xxx&pgtId=xxx
                String callbackUrl = pgtUrl;
                if (pgtUrl.contains("?")) {
                    callbackUrl = pgtUrl + "&pgtIou=" + pgtIou + "&pgtId=" + pgtId;
                } else {
                    callbackUrl = pgtUrl + "?pgtIou=" + pgtIou + "&pgtId=" + pgtId;
                }

                log.info("发送PGT回调: pgtUrl={}, pgtIou={}, pgtId={}", pgtUrl, pgtIou, pgtId);

                // 发送GET请求
                String response = restTemplate.getForObject(callbackUrl, String.class);
                log.debug("PGT回调响应: pgtUrl={}, response={}", pgtUrl, response);

            } catch (Exception e) {
                log.warn("PGT回调发送失败: pgtUrl={}, pgtIou={}, error={}", pgtUrl, pgtIou, e.getMessage());
            }
        }, ThreadPoolUtil.getThreadPool());
    }

    @Override
    public ProxyGrantingTicket getPgt(String pgtId) {
        if (StrUtil.isBlank(pgtId)) {
            return null;
        }
        String pgtKey = SsoConstants.PGT_KEY_PREFIX + pgtId;
        return RedisUtils.getCacheObject(pgtKey);
    }

    @Override
    public String getPgtIdByIou(String pgtIou) {
        if (StrUtil.isBlank(pgtIou)) {
            return null;
        }
        String pgtIouKey = SsoConstants.PGT_IOU_KEY_PREFIX + pgtIou;
        Map<String, String> iouData = RedisUtils.getCacheObject(pgtIouKey);
        if (iouData != null) {
            return iouData.get("pgtId");
        }
        return null;
    }

    @Override
    public boolean isValidPgt(String pgtId) {
        ProxyGrantingTicket pgt = getPgt(pgtId);
        if (pgt == null || pgt.isExpired()) {
            return false;
        }
        // 还需要验证关联的TGT是否有效
        return isValidTgt(pgt.getTgtId());
    }

    @Override
    public void updatePgtLastAccess(String pgtId) {
        ProxyGrantingTicket pgt = getPgt(pgtId);
        if (pgt != null) {
            pgt.setLastAccessTime(LocalDateTime.now());
            String pgtKey = SsoConstants.PGT_KEY_PREFIX + pgtId;
            RedisUtils.setCacheObject(pgtKey, pgt, Duration.ofSeconds(casProperties.getPgtExpire()));
        }
    }

    @Override
    public void destroyPgt(String pgtId) {
        if (StrUtil.isBlank(pgtId)) {
            return;
        }

        ProxyGrantingTicket pgt = getPgt(pgtId);
        if (pgt == null) {
            return;
        }

        // 删除关联的所有PT
        Set<String> proxyTickets = pgt.getProxyTickets();
        if (proxyTickets != null && !proxyTickets.isEmpty()) {
            for (String ptId : proxyTickets) {
                String ptKey = SsoConstants.PT_KEY_PREFIX + ptId;
                RedisUtils.deleteObject(ptKey);
            }
        }

        // 从TGT-PGT关联中移除
        String tgtPgtKey = SsoConstants.TGT_PGT_KEY_PREFIX + pgt.getTgtId();
        RedisUtils.getClient().getSet(tgtPgtKey).remove(pgtId);

        // 删除PGT
        String pgtKey = SsoConstants.PGT_KEY_PREFIX + pgtId;
        RedisUtils.deleteObject(pgtKey);

        log.info("销毁PGT成功: pgtId={}, tgtId={}", pgtId, pgt.getTgtId());
    }

    @Override
    public void destroyAllPgtByTgt(String tgtId) {
        if (StrUtil.isBlank(tgtId)) {
            return;
        }

        String tgtPgtKey = SsoConstants.TGT_PGT_KEY_PREFIX + tgtId;
        Set<String> pgtIds = RedisUtils.getCacheSet(tgtPgtKey);

        if (pgtIds != null && !pgtIds.isEmpty()) {
            for (String pgtId : pgtIds) {
                destroyPgt(pgtId);
            }
        }

        // 删除TGT-PGT关联Key
        RedisUtils.deleteObject(tgtPgtKey);

        log.info("销毁TGT关联的所有PGT成功: tgtId={}, count={}", tgtId, pgtIds != null ? pgtIds.size() : 0);
    }

    // ========== PT相关方法 ==========

    @Override
    public ProxyTicket grantPt(String pgtId, String targetServiceUrl) {
        // 验证PGT有效性
        ProxyGrantingTicket pgt = getPgt(pgtId);
        if (pgt == null || pgt.isExpired()) {
            log.warn("授权PT失败：PGT无效或已过期: pgtId={}", pgtId);
            return null;
        }

        // 验证关联的TGT有效性
        TicketGrantingTicket tgt = getTgt(pgt.getTgtId());
        if (tgt == null || tgt.isExpired()) {
            log.warn("授权PT失败：关联的TGT已失效: pgtId={}, tgtId={}", pgtId, pgt.getTgtId());
            return null;
        }

        // 查询目标服务应用信息
        SsoAppVo app = getAppFromServiceUrl(targetServiceUrl);

        // 生成PT ID
        String ptId = SsoConstants.PT_PREFIX + IdUtil.fastSimpleUUID();

        // 创建PT对象
        ProxyTicket pt = new ProxyTicket();
        pt.setId(ptId);
        pt.setPgtId(pgtId);
        pt.setTgtId(pgt.getTgtId());
        pt.setUserId(pgt.getUserId());
        pt.setUsername(pgt.getUsername());
        pt.setTargetServiceUrl(targetServiceUrl);
        pt.setProxyServiceUrl(pgt.getServiceUrl());
        pt.setCreateTime(LocalDateTime.now());
        pt.setExpireTime(LocalDateTime.now().plusSeconds(casProperties.getPtExpire()));
        pt.setUsed(false);

        if (app != null) {
            pt.setAppId(app.getId());
            pt.setAppCode(app.getAppCode());
        }

        // 存储PT
        String ptKey = SsoConstants.PT_KEY_PREFIX + ptId;
        RedisUtils.setCacheObject(ptKey, pt, Duration.ofSeconds(casProperties.getPtExpire()));

        // 更新PGT中的proxyTickets列表
        pgt.addProxyTicket(ptId);
        String pgtKey = SsoConstants.PGT_KEY_PREFIX + pgtId;
        RedisUtils.setCacheObject(pgtKey, pgt, Duration.ofSeconds(casProperties.getPgtExpire()));

        log.info("授权PT成功: ptId={}, pgtId={}, targetServiceUrl={}", ptId, pgtId, targetServiceUrl);
        return pt;
    }

    @Override
    public CasValidationResult validatePt(String ticket, String serviceUrl) {
        if (StrUtil.isBlank(ticket) || StrUtil.isBlank(serviceUrl)) {
            return CasValidationResult.failure("INVALID_REQUEST", "ticket或service参数为空");
        }

        // 获取PT
        String ptKey = SsoConstants.PT_KEY_PREFIX + ticket;
        ProxyTicket pt = RedisUtils.getCacheObject(ptKey);

        if (pt == null) {
            return CasValidationResult.failure("INVALID_TICKET", "ticket不存在");
        }

        // 检查是否已过期
        if (pt.isExpired()) {
            RedisUtils.deleteObject(ptKey);
            return CasValidationResult.failure("INVALID_TICKET", "ticket已过期");
        }

        // 检查是否已使用
        if (Boolean.TRUE.equals(pt.getUsed())) {
            return CasValidationResult.failure("INVALID_TICKET", "ticket已被使用");
        }

        // 验证serviceUrl匹配
        if (!validateServiceMatch(pt.getTargetServiceUrl(), serviceUrl)) {
            return CasValidationResult.failure("INVALID_SERVICE", "service不匹配");
        }

        // 标记PT为已使用
        pt.setUsed(true);
        pt.setUsedTime(LocalDateTime.now());
        RedisUtils.setCacheObject(ptKey, pt, Duration.ofSeconds(5)); // 保留5秒防止重复使用

        // 获取PGT信息
        ProxyGrantingTicket pgt = getPgt(pt.getPgtId());
        if (pgt == null) {
            return CasValidationResult.failure("INVALID_TICKET", "关联的PGT已失效");
        }

        // 获取TGT信息
        TicketGrantingTicket tgt = getTgt(pt.getTgtId());
        if (tgt == null) {
            return CasValidationResult.failure("INVALID_TICKET", "关联的TGT已失效");
        }

        // 从PGT移除该PT
        pgt.removeProxyTicket(ticket);
        String pgtKey = SsoConstants.PGT_KEY_PREFIX + pt.getPgtId();
        RedisUtils.setCacheObject(pgtKey, pgt, Duration.ofSeconds(casProperties.getPgtExpire()));

        // 构建验证结果（包含代理链）
        CasValidationResult result = CasValidationResult.success();
        result.setUserId(pt.getUserId());
        result.setUsername(pt.getUsername());
        result.setTgtId(pt.getTgtId());
        result.setRealName(tgt.getRealName());
        result.setDeptId(tgt.getDeptId());
        result.setDeptName(tgt.getDeptName());
        result.setAuthLevel(tgt.getAuthLevel());
        result.setAuthTime(pt.getCreateTime());
        result.setIsProxy(true);

        // 获取代理链
        List<String> proxyChain = getProxyChain(pt.getPgtId());
        result.setProxies(proxyChain);

        log.info("PT验证成功: ticket={}, userId={}, username={}, proxies={}",
            ticket, pt.getUserId(), pt.getUsername(), proxyChain);
        return result;
    }

    @Override
    public List<String> getProxyChain(String pgtId) {
        List<String> proxyChain = new ArrayList<>();
        if (StrUtil.isBlank(pgtId)) {
            return proxyChain;
        }

        ProxyGrantingTicket pgt = getPgt(pgtId);
        if (pgt != null && StrUtil.isNotBlank(pgt.getServiceUrl())) {
            proxyChain.add(pgt.getServiceUrl());
        }

        // 如果需要支持多层代理，可以递归查找上一级PGT
        // 当前实现为单层代理

        return proxyChain;
    }

    @Override
    public TicketGrantingTicket getLatestTgtByUserId(Long userId) {
        if (userId == null) {
            return null;
        }

        // 获取用户的所有TGT
        String userTgtKey = SsoConstants.USER_TGT_KEY_PREFIX + userId;
        Set<String> tgtIds = RedisUtils.getCacheSet(userTgtKey);

        if (tgtIds == null || tgtIds.isEmpty()) {
            log.debug("用户没有活跃的TGT: userId={}", userId);
            return null;
        }

        // 查找最新的有效TGT（按最后访问时间排序）
        TicketGrantingTicket latestTgt = null;
        LocalDateTime latestAccessTime = null;

        for (String tgtId : tgtIds) {
            TicketGrantingTicket tgt = getTgt(tgtId);
            if (tgt != null && !tgt.isExpired()) {
                if (latestTgt == null ||
                    (tgt.getLastAccessTime() != null &&
                     (latestAccessTime == null || tgt.getLastAccessTime().isAfter(latestAccessTime)))) {
                    latestTgt = tgt;
                    latestAccessTime = tgt.getLastAccessTime();
                }
            }
        }

        if (latestTgt != null) {
            log.debug("获取用户最新有效TGT: userId={}, tgtId={}, lastAccessTime={}",
                userId, latestTgt.getId(), latestAccessTime);
        } else {
            log.debug("用户没有有效的TGT: userId={}", userId);
        }

        return latestTgt;
    }

}
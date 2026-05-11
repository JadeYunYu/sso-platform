package com.galaxy.sso.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.satoken.utils.LoginHelper;
import com.galaxy.common.json.utils.JsonUtils;
import com.galaxy.common.core.constant.SystemConstants;
import com.galaxy.sso.constant.SsoConstants;
import com.galaxy.sso.domain.dto.ConsentRequest;
import com.galaxy.sso.domain.dto.RequestInfo;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.CasValidationResult;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.AuthLevel;
import com.galaxy.sso.enums.AuthType;
import com.galaxy.sso.enums.ProtocolType;
import com.galaxy.sso.service.ISsoAuthLogService;
import com.galaxy.sso.service.ISsoUserConsentService;
import com.galaxy.sso.service.OAuth2Service;
import com.galaxy.sso.service.SsoLoginService;
import com.galaxy.sso.service.TicketService;
import com.galaxy.sso.service.ISsoAppService;
import com.galaxy.sso.strategy.SsoProtocolStrategy;
import com.galaxy.sso.strategy.SsoProtocolStrategyFactory;
import com.galaxy.system.domain.SysUser;
import com.galaxy.system.domain.vo.LoginVo;
import com.galaxy.system.domain.vo.SysClientVo;
import com.galaxy.system.domain.vo.SysUserVo;
import com.galaxy.system.mapper.SysUserMapper;
import com.galaxy.system.service.IAuthStrategy;
import com.galaxy.system.service.SysLoginService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * SSO统一登录服务实现
 * 使用策略模式支持CAS、OAuth2、直接登录等多种协议
 *
 * @author galaxy
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SsoLoginServiceImpl implements SsoLoginService {

    private final SsoProtocolStrategyFactory strategyFactory;
    private final TicketService ticketService;
    private final OAuth2Service oauth2Service;
    private final ISsoAppService ssoAppService;
    private final SysLoginService sysLoginService;
    private final SysUserMapper userMapper;
    private final ISsoAuthLogService authLogService;
    private final ISsoUserConsentService ssoUserConsentService;

    @Override
    public SsoLoginVo login(String body, SysClientVo client, String grantType) {
        long startTime = System.currentTimeMillis();
        LoginUser loginUser = null;
        String tgtId = null;
        ProtocolType protocol = ProtocolType.direct;
        SsoLoginVo loginVo = null;
        SsoLoginBody loginBody = null;
        RequestInfo requestInfo = null;

        try {
            // 提取请求信息（在主线程，异步日志需要）
            requestInfo = SsoAuthLogServiceImpl.extractRequestInfo();

            // 1. 使用 IAuthStrategy 执行认证（生成 Sa-Token access_token）
            LoginVo baseLoginVo = IAuthStrategy.login(body, client, grantType);

            // 获取当前登录用户信息
            loginUser = LoginHelper.getLoginUser();
            // 2. 解析请求参数
            loginBody = JsonUtils.parseObject(body, SsoLoginBody.class);

            // 3. 创建 TGT（所有模式都需要）
            TicketGrantingTicket tgt = ticketService.createTgt(loginUser, AuthLevel.L1.getCode());
            tgtId = tgt.getId();

            // 4. 使用策略模式处理登录逻辑
            SsoProtocolStrategy strategy = strategyFactory.getStrategy(loginBody);
            protocol = strategy.getProtocol();
            loginVo = strategy.login(loginBody, tgt, loginUser);

            // 5. 合并基础登录信息
            mergeBaseLoginVo(loginVo, baseLoginVo);

            // 6. 记录登录日志（异步方法内部会获取应用信息）
            authLogService.logLogin(loginVo, loginUser, tgtId, protocol, AuthType.LOGIN,
                loginBody, requestInfo, true, null, null, startTime);

            return loginVo;

        } catch (Exception e) {
            // 记录登录失败日志
            authLogService.logLogin(loginVo, loginUser, tgtId, protocol, AuthType.LOGIN,
                loginBody, requestInfo, false, "LOGIN_FAILED", e.getMessage(), startTime);
            throw e;
        }
    }

    @Override
    public Map<String, Object> checkStatus(String service, String oauthClientId, String redirectUri,
                                            String scope, String state, String tgtId) {
        // 构建请求参数对象
        SsoLoginBody loginBody = new SsoLoginBody();
        loginBody.setService(service);
        loginBody.setOauthClientId(oauthClientId);
        loginBody.setRedirectUri(redirectUri);
        loginBody.setScope(scope);
        loginBody.setState(state);

        // 检查是否已登录
        boolean isLoggedIn = StrUtil.isNotBlank(tgtId) && ticketService.isValidTgt(tgtId);

        // 使用策略模式处理状态检查
        SsoProtocolStrategy strategy = strategyFactory.getStrategy(loginBody);
        return strategy.checkStatus(loginBody, tgtId, isLoggedIn);
    }

    @Override
    public Map<String, Object> handleConsentByUserId(ConsentRequest request, Long userId) {
        long startTime = System.currentTimeMillis();
        boolean approved = Boolean.TRUE.equals(request.getApproved());
        Map<String, Object> result = new HashMap<>();

        // 提取请求信息
        RequestInfo requestInfo = SsoAuthLogServiceImpl.extractRequestInfo();

        // 获取用户信息
        SysUserVo user = userMapper.selectVoById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在: " + userId);
        }

        // 获取应用信息
        SsoAppVo app = ssoAppService.queryByClientId(request.getOauthClientId());

        try {
            if (!approved) {
                // 用户拒绝授权
                String redirectUrl = request.getRedirectUri() + "?error=access_denied";
                if (StrUtil.isNotBlank(request.getState())) {
                    redirectUrl += "&state=" + request.getState();
                }
                result.put("approved", false);
                result.put("redirectUrl", redirectUrl);
                log.info("OAuth2授权确认：用户拒绝");
            } else {
                // 用户同意授权
                String code = oauth2Service.generateAuthorizationCode(
                    request.getOauthClientId(), request.getRedirectUri(), request.getScope(), userId);

                String redirectUrl = buildRedirectUrl(request.getRedirectUri(), "code", code);
                if (StrUtil.isNotBlank(request.getState())) {
                    redirectUrl += "&state=" + request.getState();
                }

                // 保存用户授权记录
                ssoUserConsentService.saveConsent(
                    userId,
                    user.getUserName(),
                    request.getOauthClientId(),
                    app != null ? app.getId() : null,
                    app != null ? app.getAppName() : null,
                    request.getScope(),
                    requestInfo.getIpaddr(),
                    requestInfo.getBrowser()
                );

                result.put("approved", true);
                result.put("code", code);
                result.put("redirectUrl", redirectUrl);
                log.info("OAuth2授权确认：用户同意，生成code={}", code);
            }

            return result;

        } catch (Exception e) {
            log.error("授权确认失败: {}", e.getMessage());
            throw e;
        }
    }

    @Override
    public SsoLoginVo validateTicketForFrontend(String ticket, String service, String clientId) {
        // 1. 验证 ticket（日志已在 ticketService.validateSt 内部记录）
        CasValidationResult validationResult = ticketService.validateSt(ticket, service);

        if (!validationResult.isSuccess()) {
            throw new RuntimeException(validationResult.getErrorMessage());
        }

        // 2. 获取用户信息
        Long userId = validationResult.getUserId();
        String username = validationResult.getUsername();

        SysUserVo user = userMapper.selectVoOne(
            new LambdaQueryWrapper<SysUser>().eq(SysUser::getUserId, userId));
        if (user == null) {
            throw new RuntimeException("用户不存在: " + userId);
        }
        if (SystemConstants.DISABLE.equals(user.getStatus())) {
            throw new RuntimeException("用户已被停用: " + username);
        }

        // 3. 构建 LoginUser
        LoginUser loginUser = sysLoginService.buildLoginUser(user);

        // 4. 获取客户端配置
        loginUser.setClientKey(clientId);
        loginUser.setDeviceType("web");

        // 5. 生成 Sa-Token token
        SaLoginParameter model = new SaLoginParameter();
        model.setDeviceType("web");
        model.setExtra(LoginHelper.CLIENT_KEY, clientId);
        LoginHelper.login(loginUser, model);

        // 6. 获取 TGT ID
        String tgtId = validationResult.getTgtId();

        // 7. 构建返回结果
        SsoLoginVo loginVo = new SsoLoginVo();
        loginVo.setAccessToken(StpUtil.getTokenValue());
        loginVo.setExpireIn(StpUtil.getTokenTimeout());
        loginVo.setClientId(clientId);
        loginVo.setTgtId(tgtId);
        loginVo.setLoginMode("ticket");

        log.info("前端Ticket验证登录成功: ticket={}, userId={}, username={}, token={}",
            ticket, userId, username, loginVo.getAccessToken());

        return loginVo;
    }

    /**
     * 合并基础登录信息到SsoLoginVo
     */
    private void mergeBaseLoginVo(SsoLoginVo loginVo, LoginVo baseLoginVo) {
        loginVo.setAccessToken(baseLoginVo.getAccessToken());
        loginVo.setRefreshToken(baseLoginVo.getRefreshToken());
        loginVo.setExpireIn(baseLoginVo.getExpireIn());
        loginVo.setRefreshExpireIn(baseLoginVo.getRefreshExpireIn());
        loginVo.setClientId(baseLoginVo.getClientId());
        loginVo.setForceChangePwd(baseLoginVo.getForceChangePwd());
        loginVo.setPwdExpiring(baseLoginVo.getPwdExpiring());
        loginVo.setPwdExpireDays(baseLoginVo.getPwdExpireDays());
    }

    /**
     * 构建重定向URL
     */
    private String buildRedirectUrl(String baseUrl, String paramName, String paramValue) {
        if (StrUtil.isBlank(baseUrl)) {
            return null;
        }
        String separator = baseUrl.contains("?") ? "&" : "?";
        return baseUrl + separator + paramName + "=" + paramValue;
    }
}
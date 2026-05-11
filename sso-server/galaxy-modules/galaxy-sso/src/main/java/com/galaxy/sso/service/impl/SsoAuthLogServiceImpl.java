package com.galaxy.sso.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.useragent.UserAgent;
import cn.hutool.http.useragent.UserAgentUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.core.enums.NormalDisable;
import com.galaxy.common.core.utils.ServletUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.core.utils.ip.AddressUtils;
import com.galaxy.common.mybatis.core.page.PageQuery;
import com.galaxy.common.mybatis.core.page.TableDataInfo;
import com.galaxy.sso.domain.SsoAuthLog;
import com.galaxy.sso.domain.bo.SsoAuthLogBo;
import com.galaxy.sso.domain.dto.ConsentRequest;
import com.galaxy.sso.domain.dto.RequestInfo;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.vo.CasValidationResult;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoAuthLogVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.AuthType;
import com.galaxy.sso.enums.ProtocolType;
import com.galaxy.sso.mapper.SsoAuthLogMapper;
import com.galaxy.sso.service.ISsoAppService;
import com.galaxy.sso.service.ISsoAuthLogService;
import com.galaxy.system.domain.vo.SysUserVo;
import com.galaxy.system.service.ISysUserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * SSO认证日志服务实现
 *
 * @author galaxy
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SsoAuthLogServiceImpl implements ISsoAuthLogService {

    private final SsoAuthLogMapper baseMapper;
    private final ISsoAppService ssoAppService;
    private final ISysUserService sysUserService;

    /**
     * SSO用户中心默认应用信息（用于 direct 协议类型）
     * 该应用不存储在 sso_app 表中，仅用于日志记录
     */
    private static final Long SSO_USER_WEB_APP_ID = 1L;
    private static final String SSO_USER_WEB_APP_CODE = "sso-user-web";
    private static final String SSO_USER_WEB_APP_NAME = "SSO用户中心";

    /**
     * 获取 SSO 用户中心默认应用信息
     */
    private static SsoAppVo getSsoUserWebDefaultApp() {
        SsoAppVo app = new SsoAppVo();
        app.setId(SSO_USER_WEB_APP_ID);
        app.setAppCode(SSO_USER_WEB_APP_CODE);
        app.setAppName(SSO_USER_WEB_APP_NAME);
        return app;
    }

    /**
     * 提取请求信息（在主线程调用）
     */
    public static RequestInfo extractRequestInfo() {
        RequestInfo info = new RequestInfo();
        HttpServletRequest request = ServletUtils.getRequest();
        if (request != null) {
            String ip = ServletUtils.getClientIP(request);
            info.setIpaddr(ip);
            info.setLoginLocation(AddressUtils.getRealAddressByIP(ip));

            UserAgent userAgent = UserAgentUtil.parse(request.getHeader("User-Agent"));
            info.setBrowser(userAgent.getBrowser().getName());
            info.setOs(userAgent.getOs().getName());
            info.setDeviceType(userAgent.getPlatform().getName());
        }
        return info;
    }

    @Override
    public TableDataInfo<SsoAuthLogVo> queryPageList(SsoAuthLogBo bo, PageQuery query) {
        LambdaQueryWrapper<SsoAuthLog> lqw = buildQueryWrapper(bo);
        if (StringUtils.isBlank(query.getOrderByColumn())) {
            lqw.orderByDesc(SsoAuthLog::getAuthTime);
        }
        Page<SsoAuthLogVo> page = baseMapper.selectVoPage(query.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Async
    @Override
    public void logLogin(SsoLoginVo loginVo, LoginUser loginUser, String tgtId, ProtocolType protocol,
                         AuthType authType, SsoLoginBody loginBody, RequestInfo requestInfo,
                          boolean success, String errorCode, String errorMsg, long startTime) {
        SsoAuthLog authLog = new SsoAuthLog();
        authLog.setAuthType(authType.getCode());
        authLog.setProtocol(protocol.name());
        authLog.setTgtId(tgtId);
        authLog.setStatus(success ? "0" : "1");
        authLog.setErrorCode(errorCode);
        authLog.setErrorMsg(errorMsg);
        authLog.setAuthTime(LocalDateTime.now());
        authLog.setDurationMs((int) (System.currentTimeMillis() - startTime));
        authLog.setAuthLevel("L1");

        // 用户信息
        setUserInfo(authLog, loginUser);

        // 异步获取应用信息（根据协议类型）
        SsoAppVo app = getAppInfoFromLoginBody(loginBody, protocol);
        setAppInfo(authLog, app);

        // 请求信息
        setRequestInfo(authLog, requestInfo);

        // 协议特有字段（serviceUrl 统一存储 CAS service 和 OAuth2 redirectUri）
        if (loginBody != null) {
            if (ProtocolType.cas.name().equals(protocol.name())) {
                authLog.setServiceUrl(loginBody.getService());
                authLog.setTicketId(loginVo != null ? loginVo.getTicket() : null);
            } else if (ProtocolType.oauth2.name().equals(protocol.name())) {
                // OAuth2: redirectUri 统一存入 serviceUrl，scope 单独存储
                authLog.setServiceUrl(loginBody.getRedirectUri());
                authLog.setScope(loginBody.getScope());
            }
        }

        baseMapper.insert(authLog);
        log.info("记录登录日志: userId={}, protocol={}, success={}", authLog.getUserId(), protocol, success);
    }

    @Async
    @Override
    public void logValidate(String ticket, String service, CasValidationResult result,
                            ProtocolType protocol, RequestInfo requestInfo, long startTime) {
        SsoAuthLog authLog = new SsoAuthLog();
        authLog.setAuthType(AuthType.VALIDATE.getCode());
        authLog.setProtocol(protocol.name());
        authLog.setTicketId(ticket);
        authLog.setServiceUrl(service);
        authLog.setTgtId(result.getTgtId());
        authLog.setAuthTime(LocalDateTime.now());
        authLog.setDurationMs((int) (System.currentTimeMillis() - startTime));

        SsoAppVo app = ssoAppService.queryByServiceUrl(service);
        setAppInfo(authLog, app);
        // 验证结果
        if (result.isSuccess()) {
            authLog.setStatus(NormalDisable.NORMAL.getCode());
            authLog.setUserId(result.getUserId());
            authLog.setUsername(result.getUsername());
            authLog.setRealName(result.getRealName());
            authLog.setDeptId(result.getDeptId());
            authLog.setDeptName(result.getDeptName());
            authLog.setAuthLevel(result.getAuthLevel());
        } else {
            authLog.setStatus(NormalDisable.DISABLE.getCode());
            authLog.setErrorCode(result.getErrorCode());
            authLog.setErrorMsg(result.getErrorMessage());
        }

        // 请求信息
        setRequestInfo(authLog, requestInfo);

        baseMapper.insert(authLog);
        log.info("记录票据验证日志: ticket={}, success={}", ticket, result.isSuccess());
    }

    @Override
    public void logLogout(String tgtId, LoginUser loginUser, String service) {
        RequestInfo requestInfo = extractRequestInfo();
        SsoAuthLog authLog = new SsoAuthLog();
        authLog.setAuthType(AuthType.LOGOUT.getCode());
        authLog.setProtocol(ProtocolType.cas.name());
        authLog.setTgtId(tgtId);
        setUserInfo(authLog, loginUser);
        authLog.setStatus(NormalDisable.NORMAL.getCode());
        authLog.setAuthTime(LocalDateTime.now());

        if (StringUtils.isNotBlank(service)) {
            SsoAppVo app = ssoAppService.queryByServiceUrl(service);
            setAppInfo(authLog, app);
        }

        // 请求信息（logout只记录IP和位置）
        if (requestInfo != null) {
            authLog.setIpaddr(requestInfo.getIpaddr());
            authLog.setLoginLocation(requestInfo.getLoginLocation());
        }

        baseMapper.insert(authLog);
        log.info("记录登出日志: tgtId={}, userId={}", tgtId, loginUser.getUserId());
    }

    @Async
    @Override
    public void logLogoutOAuth2(OAuth2AccessToken accessToken, SsoAppVo app) {
        SsoAuthLog authLog = new SsoAuthLog();
        authLog.setAuthType(AuthType.LOGOUT.getCode());
        authLog.setProtocol(ProtocolType.oauth2.name());
        authLog.setTgtId(accessToken.getTgtId());
        authLog.setTicketId(accessToken.getTokenId());
        authLog.setStatus(NormalDisable.NORMAL.getCode());
        authLog.setAuthTime(LocalDateTime.now());

        // 用户信息（从 accessToken 和数据库获取）
        authLog.setUserId(accessToken.getUserId());
        authLog.setUsername(accessToken.getUsername());
        SysUserVo user = sysUserService.selectUserById(accessToken.getUserId());
        if (user != null) {
            authLog.setRealName(user.getNickName());
            authLog.setDeptId(user.getDeptId());
            authLog.setDeptName(user.getDeptName());
        }

        // 应用信息
        setAppInfo(authLog, app);

        // OAuth2 特有字段
        authLog.setScope(accessToken.getScope());

        baseMapper.insert(authLog);
        log.info("记录OAuth2登出日志: tokenId={}, userId={}, clientId={}",
            accessToken.getTokenId(), accessToken.getUserId(), accessToken.getClientId());
    }

    @Async
    @Override
    public void logConsent(ConsentRequest request, LoginUser loginUser, SsoAppVo app,
                            RequestInfo requestInfo, boolean approved, long startTime) {
        SsoAuthLog authLog = new SsoAuthLog();
        authLog.setAuthType(AuthType.CONSENT.getCode());
        authLog.setProtocol(ProtocolType.oauth2.name());
        authLog.setScope(request.getScope());
        // redirectUri 统一存入 serviceUrl
        authLog.setServiceUrl(request.getRedirectUri());
        authLog.setStatus(approved ? "0" : "1");
        authLog.setAuthTime(LocalDateTime.now());
        authLog.setDurationMs((int) (System.currentTimeMillis() - startTime));

        // 用户信息
        setUserInfo(authLog, loginUser);

        // 应用信息
        setAppInfo(authLog, app);

        // 请求信息
        setRequestInfo(authLog, requestInfo);

        if (!approved) {
            authLog.setErrorCode("access_denied");
            authLog.setErrorMsg("用户拒绝授权");
        }

        baseMapper.insert(authLog);
        log.info("记录授权确认日志: appId={}, approved={}", app != null ? app.getId() : null, approved);
    }

    @Override
    public Map<String, Object> statistics(SsoAuthLogBo bo) {
        Map<String, Object> result = new HashMap<>();

        LambdaQueryWrapper<SsoAuthLog> lqw = buildQueryWrapper(bo);

        // 总数统计
        Long total = baseMapper.selectCount(lqw);
        result.put("total", total);

        // 成功/失败统计
        LambdaQueryWrapper<SsoAuthLog> successLqw = buildQueryWrapper(bo).eq(SsoAuthLog::getStatus, "0");
        Long successCount = baseMapper.selectCount(successLqw);
        result.put("successCount", successCount);
        result.put("failCount", total - successCount);

        // 协议分布
        Map<String, Long> protocolStats = new HashMap<>();
        baseMapper.selectList(buildQueryWrapper(bo)).forEach(log -> {
            protocolStats.merge(log.getProtocol(), 1L, Long::sum);
        });
        result.put("protocolStats", protocolStats);

        return result;
    }

    /**
     * 根据登录参数异步获取应用信息
     * CAS模式：从 service URL 匹配应用的 serviceUrlList
     * OAuth2模式：从 oauthClientId 查询
     * Direct模式：返回 SSO 用户中心默认应用
     *
     * @param loginBody 登录参数
     * @param protocol  协议类型
     * @return 应用信息
     */
    private SsoAppVo getAppInfoFromLoginBody(SsoLoginBody loginBody, ProtocolType protocol) {
        // Direct模式：用户直接访问SSO用户中心，返回默认应用信息
        if (ProtocolType.direct == protocol) {
            return getSsoUserWebDefaultApp();
        }

        if (loginBody == null) {
            return null;
        }

        // CAS模式：从 service URL 匹配
        if (ProtocolType.cas == protocol && StrUtil.isNotBlank(loginBody.getService())) {
            return ssoAppService.queryByServiceUrl(loginBody.getService());
        }

        // OAuth2模式：从 oauthClientId 查询
        if (ProtocolType.oauth2 == protocol && StrUtil.isNotBlank(loginBody.getOauthClientId())) {
            return ssoAppService.queryByClientId(loginBody.getOauthClientId());
        }

        return null;
    }

    /**
     * 设置用户信息
     */
    private void setUserInfo(SsoAuthLog authLog, LoginUser loginUser) {
        if (loginUser != null) {
            authLog.setUserId(loginUser.getUserId());
            authLog.setUsername(loginUser.getUsername());
            authLog.setRealName(loginUser.getNickname());
            authLog.setDeptId(loginUser.getDeptId());
            authLog.setDeptName(loginUser.getDeptName());
        }
    }

    /**
     * 设置应用信息
     */
    private void setAppInfo(SsoAuthLog authLog, SsoAppVo app) {
        if (app != null) {
            authLog.setAppId(app.getId());
            authLog.setAppCode(app.getAppCode());
            authLog.setAppName(app.getAppName());
        }
    }

    /**
     * 设置请求信息
     */
    private void setRequestInfo(SsoAuthLog authLog, RequestInfo requestInfo) {
        if (requestInfo != null) {
            authLog.setIpaddr(requestInfo.getIpaddr());
            authLog.setLoginLocation(requestInfo.getLoginLocation());
            authLog.setBrowser(requestInfo.getBrowser());
            authLog.setOs(requestInfo.getOs());
            authLog.setDeviceType(requestInfo.getDeviceType());
        }
    }

    /**
     * 构建查询条件
     */
    private LambdaQueryWrapper<SsoAuthLog> buildQueryWrapper(SsoAuthLogBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<SsoAuthLog> lqw = new LambdaQueryWrapper<>();
        lqw.eq(ObjectUtil.isNotNull(bo.getUserId()), SsoAuthLog::getUserId, bo.getUserId())
           .like(StringUtils.isNotBlank(bo.getUsername()), SsoAuthLog::getUsername, bo.getUsername())
           .eq(ObjectUtil.isNotNull(bo.getAppId()), SsoAuthLog::getAppId, bo.getAppId())
           .eq(StringUtils.isNotBlank(bo.getAppCode()), SsoAuthLog::getAppCode, bo.getAppCode())
           .like(StringUtils.isNotBlank(bo.getAppName()), SsoAuthLog::getAppName, bo.getAppName())
           .eq(StringUtils.isNotBlank(bo.getAuthType()), SsoAuthLog::getAuthType, bo.getAuthType())
           .eq(StringUtils.isNotBlank(bo.getProtocol()), SsoAuthLog::getProtocol, bo.getProtocol())
           .eq(StringUtils.isNotBlank(bo.getStatus()), SsoAuthLog::getStatus, bo.getStatus())
           .eq(StringUtils.isNotBlank(bo.getTgtId()), SsoAuthLog::getTgtId, bo.getTgtId())
           // 时间范围查询（从 params 中获取）
           .between(params.get("beginTime") != null && params.get("endTime") != null,
               SsoAuthLog::getAuthTime, params.get("beginTime"), params.get("endTime"));
        return lqw;
    }

}
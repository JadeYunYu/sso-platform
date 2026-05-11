package com.galaxy.sso.service;

import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.sso.domain.dto.ConsentRequest;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.system.domain.vo.SysClientVo;

import java.util.Map;

/**
 * SSO统一登录服务接口
 *
 * @author galaxy
 */
public interface SsoLoginService {

    /**
     * 统一登录处理
     *
     * @param body      登录请求JSON
     * @param client    Sa-Token客户端配置
     * @param grantType 授权类型
     * @return 登录结果
     */
    SsoLoginVo login(String body, SysClientVo client, String grantType);

    /**
     * 登录状态检查
     *
     * @param service       CAS服务URL
     * @param oauthClientId OAuth2客户端ID
     * @param redirectUri   重定向URI
     * @param scope         授权范围
     * @param state         状态参数
     * @param tgtId         TGT ID
     * @return 状态信息
     */
    Map<String, Object> checkStatus(String service, String oauthClientId, String redirectUri,
                                     String scope, String state, String tgtId);

    /**
     * OAuth2授权确认处理（通过用户ID）
     * 不依赖 Sa-Token session，直接通过 userId 处理
     *
     * @param request 授权确认请求
     * @param userId  用户ID
     * @return 处理结果
     */
    Map<String, Object> handleConsentByUserId(ConsentRequest request, Long userId);

    /**
     * 前端Ticket验证登录
     * 用于前后端分离的前端应用（如sso-admin-web）验证ticket并获取token
     *
     * @param ticket  ST票据
     * @param service 服务URL
     * @param clientId Sa-Token客户端ID（如sso-admin-web）
     * @return 登录结果（包含token和用户信息）
     */
    SsoLoginVo validateTicketForFrontend(String ticket, String service, String clientId);
}
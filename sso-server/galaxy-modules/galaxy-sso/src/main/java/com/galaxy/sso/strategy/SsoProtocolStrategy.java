package com.galaxy.sso.strategy;

import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.sso.domain.dto.SsoLoginBody;
import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.TicketGrantingTicket;
import com.galaxy.sso.domain.vo.SsoAppVo;
import com.galaxy.sso.domain.vo.SsoLoginVo;
import com.galaxy.sso.enums.ProtocolType;

import java.util.Map;

/**
 * SSO协议策略接口
 * 支持CAS、OAuth2、直接登录等多种协议
 *
 * @author galaxy
 */
public interface SsoProtocolStrategy {

    /**
     * 判断是否匹配当前协议（根据请求参数）
     *
     * @param loginBody 登录请求参数
     * @return 是否匹配
     */
    boolean matches(SsoLoginBody loginBody);

    /**
     * 执行登录逻辑
     *
     * @param loginBody 登录请求参数
     * @param tgt       已创建的TGT
     * @param loginUser 登录用户信息
     * @return 登录结果
     */
    SsoLoginVo login(SsoLoginBody loginBody, TicketGrantingTicket tgt, LoginUser loginUser);

    /**
     * 执行状态检查逻辑
     *
     * @param loginBody   请求参数
     * @param tgtId       TGT ID
     * @param isLoggedIn  是否已登录
     * @return 状态检查结果
     */
    Map<String, Object> checkStatus(SsoLoginBody loginBody, String tgtId, boolean isLoggedIn);

    /**
     * 构建退出通知内容
     *
     * @param tgt        TGT票据
     * @param app        目标应用
     * @param sessionInfo 会话信息
     * @param initiatorClientId 发起退出的应用clientId（可选，用于排除发起方）
     * @return 通知内容（CAS为SAML XML，OAuth2为JSON）
     */
    String buildNotificationContent(TicketGrantingTicket tgt, SsoAppVo app,
                                    AppSessionInfo sessionInfo, String initiatorClientId);

    /**
     * 发送退出通知
     *
     * @param app     目标应用
     * @param content 通知内容
     * @return 是否发送成功
     */
    boolean sendNotification(SsoAppVo app, String content);

    /**
     * 协议名称
     *
     * @return 协议名称（cas/oauth2/direct）
     */
    ProtocolType getProtocol();

    /**
     * 策略优先级（数字越小优先级越高）
     * CAS > OAuth2 > Direct
     *
     * @return 优先级
     */
    int getPriority();
}
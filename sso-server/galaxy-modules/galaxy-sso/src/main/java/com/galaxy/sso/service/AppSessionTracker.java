package com.galaxy.sso.service;

import com.galaxy.sso.domain.session.AppSessionInfo;
import com.galaxy.sso.domain.ticket.OAuth2AccessToken;
import com.galaxy.sso.domain.ticket.ServiceTicket;

import java.util.Set;

/**
 * 应用会话追踪服务
 * 用于追踪用户在各个应用中的登录会话，支持统一退出通知
 *
 * @author galaxy
 */
public interface AppSessionTracker {

    /**
     * 注册CAS会话
     * 当用户通过CAS协议登录应用时，记录会话信息
     *
     * @param tgtId TGT ID
     * @param st    Service Ticket
     */
    void registerCasSession(String tgtId, ServiceTicket st);

    /**
     * 注册OAuth2会话
     * 当用户通过OAuth2协议登录应用时，记录会话信息
     *
     * @param tgtId TGT ID
     * @param token OAuth2 Access Token
     * @param appId 应用ID
     * @param appCode 应用编码
     */
    void registerOAuth2Session(String tgtId, OAuth2AccessToken token, Long appId, String appCode);

    /**
     * 获取TGT关联的所有应用会话
     *
     * @param tgtId TGT ID
     * @return 应用会话信息集合
     */
    Set<AppSessionInfo> getAppSessions(String tgtId);

    /**
     * 获取已登录应用ID列表
     *
     * @param tgtId TGT ID
     * @return 应用ID集合
     */
    Set<Long> getLoggedAppIds(String tgtId);

    /**
     * 清除TGT关联的所有会话记录
     * 当用户完全退出时调用
     *
     * @param tgtId TGT ID
     */
    void clearSessions(String tgtId);

    /**
     * 移除单个应用的会话记录
     * 当用户从单个应用退出时调用（保留TGT，支持单应用退出模式）
     *
     * @param tgtId TGT ID
     * @param appId 应用ID
     */
    void removeSession(String tgtId, Long appId);

}
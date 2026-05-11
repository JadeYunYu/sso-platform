package com.galaxy.sso.service;

import com.galaxy.sso.domain.vo.LogoutResult;

/**
 * SSO统一退出服务
 * 提供统一的退出入口，支持多种退出场景
 *
 * @author galaxy
 */
public interface SsoLogoutService {

    /**
     * SSO用户中心退出
     * 用户从SSO用户中心主动退出，通知所有已登录的应用
     *
     * @param tgtId TGT ID
     * @return 退出结果
     */
    LogoutResult logoutFromCenter(String tgtId);

    /**
     * 客户端应用发起退出
     * 用户从某个客户端应用发起退出，通知其他已登录的应用（排除发起方）
     *
     * @param tgtId        TGT ID
     * @param initiatorAppId 发起退出的应用ID
     * @param initiatorClientId 发起退出的应用clientId
     * @return 退出结果
     */
    LogoutResult logoutFromApp(String tgtId, Long initiatorAppId, String initiatorClientId);

}
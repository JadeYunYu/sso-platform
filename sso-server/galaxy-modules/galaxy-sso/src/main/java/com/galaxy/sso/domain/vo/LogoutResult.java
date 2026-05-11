package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Set;

/**
 * CAS登出结果对象
 *
 * @author galaxy
 */
@Data
public class LogoutResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 已通知的应用ID集合
     */
    private Set<Long> notifiedApps;

    /**
     * TGT ID
     */
    private String tgtId;

    /**
     * 退出来源: center/app/oauth2
     */
    private String logoutSource;

    /**
     * 发起退出的应用ID（客户端应用发起退出时有值）
     */
    private Long initiatorAppId;

    /**
     * 发起退出的应用clientId
     */
    private String initiatorClientId;

    /**
     * 退出时间
     */
    private LocalDateTime logoutTime;

    /**
     * 是否已发送通知
     */
    private boolean notificationsSent;

    /**
     * 创建成功结果（SSO用户中心退出）
     */
    public static LogoutResult success(Long userId, String username, Set<Long> notifiedApps, String tgtId) {
        LogoutResult result = new LogoutResult();
        result.setSuccess(true);
        result.setUserId(userId);
        result.setUsername(username);
        result.setNotifiedApps(notifiedApps);
        result.setTgtId(tgtId);
        result.setLogoutSource("center");
        result.setLogoutTime(LocalDateTime.now());
        result.setNotificationsSent(notifiedApps != null && !notifiedApps.isEmpty());
        return result;
    }

    /**
     * 创建成功结果（客户端应用发起退出）
     */
    public static LogoutResult successFromApp(Long userId, String username, Set<Long> notifiedApps,
                                                String tgtId, Long initiatorAppId, String initiatorClientId) {
        LogoutResult result = new LogoutResult();
        result.setSuccess(true);
        result.setUserId(userId);
        result.setUsername(username);
        result.setNotifiedApps(notifiedApps);
        result.setTgtId(tgtId);
        result.setLogoutSource("app");
        result.setInitiatorAppId(initiatorAppId);
        result.setInitiatorClientId(initiatorClientId);
        result.setLogoutTime(LocalDateTime.now());
        result.setNotificationsSent(notifiedApps != null && !notifiedApps.isEmpty());
        return result;
    }

    /**
     * 创建成功结果（OAuth2 Token退出）
     */
    public static LogoutResult successFromOAuth2(Long userId, String username, Set<Long> notifiedApps,
                                                   String tgtId, String initiatorClientId) {
        LogoutResult result = new LogoutResult();
        result.setSuccess(true);
        result.setUserId(userId);
        result.setUsername(username);
        result.setNotifiedApps(notifiedApps);
        result.setTgtId(tgtId);
        result.setLogoutSource("oauth2");
        result.setInitiatorClientId(initiatorClientId);
        result.setLogoutTime(LocalDateTime.now());
        result.setNotificationsSent(notifiedApps != null && !notifiedApps.isEmpty());
        return result;
    }

    /**
     * 创建失败结果
     */
    public static LogoutResult fail() {
        LogoutResult result = new LogoutResult();
        result.setSuccess(false);
        result.setLogoutTime(LocalDateTime.now());
        return result;
    }
}
package com.galaxy.sso.domain.session;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 应用会话信息
 * 用于追踪用户在各个应用中的登录会话
 *
 * @author galaxy
 */
@Data
public class AppSessionInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用编码
     */
    private String appCode;

    /**
     * OAuth2 clientId (OAuth2会话才有)
     */
    private String clientId;

    /**
     * 协议类型: "cas" / "oauth2"
     */
    private String protocol;

    /**
     * 会话标识: ST ID 或 Token ID
     */
    private String sessionId;

    /**
     * 登录时间
     */
    private LocalDateTime loginTime;

    /**
     * CAS serviceUrl 或 OAuth2 redirectUri
     */
    private String serviceUrl;

    /**
     * 创建CAS会话信息
     */
    public static AppSessionInfo fromCasSession(Long appId, String appCode, String stId, String serviceUrl) {
        AppSessionInfo info = new AppSessionInfo();
        info.setAppId(appId);
        info.setAppCode(appCode);
        info.setProtocol("cas");
        info.setSessionId(stId);
        info.setServiceUrl(serviceUrl);
        info.setLoginTime(LocalDateTime.now());
        return info;
    }

    /**
     * 创建OAuth2会话信息
     */
    public static AppSessionInfo fromOAuth2Session(Long appId, String appCode, String clientId, String tokenId) {
        AppSessionInfo info = new AppSessionInfo();
        info.setAppId(appId);
        info.setAppCode(appCode);
        info.setClientId(clientId);
        info.setProtocol("oauth2");
        info.setSessionId(tokenId);
        info.setLoginTime(LocalDateTime.now());
        return info;
    }

}
package com.galaxy.sso.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * SSO 前端应用配置属性
 * CAS 和 OAuth2 共用此配置
 *
 * @author galaxy
 */
@Component
@ConfigurationProperties(prefix = "sso.frontend")
public class SsoFrontendProperties {

    /**
     * SSO 前端应用地址（sso-user-web）
     * 例如：http://localhost:3000 或 https://sso.jmc.com
     */
    private String baseUrl = "http://localhost:3000";

    /**
     * 登录页路径
     */
    private String loginPath = "/login";

    /**
     * 授权确认页路径
     */
    private String consentPath = "/consent";

    /**
     * 退出成功页路径
     */
    private String logoutPath = "/logout";

    /**
     * 获取完整登录页地址
     */
    public String getLoginUrl() {
        return baseUrl + loginPath;
    }

    /**
     * 获取完整授权确认页地址
     */
    public String getConsentUrl() {
        return baseUrl + consentPath;
    }

    /**
     * 获取完整退出成功页地址
     */
    public String getLogoutUrl() {
        return baseUrl + logoutPath;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getLoginPath() {
        return loginPath;
    }

    public void setLoginPath(String loginPath) {
        this.loginPath = loginPath;
    }

    public String getConsentPath() {
        return consentPath;
    }

    public void setConsentPath(String consentPath) {
        this.consentPath = consentPath;
    }

    public String getLogoutPath() {
        return logoutPath;
    }

    public void setLogoutPath(String logoutPath) {
        this.logoutPath = logoutPath;
    }
}
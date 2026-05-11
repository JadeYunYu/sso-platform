package com.galaxy.sso.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * SSO安全配置属性
 *
 * @author galaxy
 */
@Data
@Component
@ConfigurationProperties(prefix = "sso.security")
public class SsoSecurityProperties {

    /**
     * 严格URL验证模式
     * 开启后，无appCode时必须匹配所有应用的URL白名单
     */
    private Boolean strictUrlValidation = true;

    /**
     * 开发模式
     * 开启后允许localhost和私有IP地址
     */
    private Boolean devMode = false;

    /**
     * 允许私有IP地址
     * 如：10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16
     */
    private Boolean allowPrivateIp = false;

    /**
     * 允许localhost域名
     */
    private Boolean allowLocalhost = false;

    /**
     * 允许的URL协议列表
     * 默认只允许https
     */
    private List<String> allowedProtocols = List.of("https");

    /**
     * 是否启用授权确认机制
     */
    private Boolean enableConsent = true;

    /**
     * URL验证失败时是否记录日志
     */
    private Boolean logValidationFailure = true;

}
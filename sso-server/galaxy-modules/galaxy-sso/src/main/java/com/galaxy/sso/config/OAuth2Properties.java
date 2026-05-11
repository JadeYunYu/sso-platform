package com.galaxy.sso.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * OAuth2配置属性
 *
 * @author galaxy
 */
@Component
@ConfigurationProperties(prefix = "sso.oauth2")
public class OAuth2Properties {

    /**
     * issuer标识
     */
    private String issuer = "https://sso.jmc.com";

    /**
     * Access Token有效期（秒）
     */
    private Long accessTokenExpire = 3600L;

    /**
     * Refresh Token有效期（秒）
     */
    private Long refreshTokenExpire = 86400L;

    /**
     * ID Token有效期（秒）
     * OIDC ID Token 默认与 Access Token 同有效期
     */
    private Long idTokenExpire = 3600L;

    /**
     * 授权码有效期（秒）
     */
    private Long codeExpire = 60L;

    /**
     * 是否启用JWT格式Token
     * true: Access Token使用JWT格式（OIDC标准）
     * false: Access Token使用UUID格式（纯OAuth2）
     */
    private Boolean jwtTokenEnabled = true;

    /**
     * 是否启用OIDC
     */
    private Boolean oidcEnabled = true;

    /**
     * JWT签名算法（RS256或HS256）
     */
    private String jwtAlgorithm = "RS256";

    /**
     * RSA私钥（Base64编码，PKCS#8格式）
     * 用于签发ID Token
     */
    private String rsaPrivateKeyBase64;

    /**
     * RSA公钥（Base64编码）
     * 用于JWK Set
     */
    private String rsaPublicKeyBase64;

    /**
     * RSA密钥ID（kid）
     * 用于JWK Set中的kid字段
     */
    private String rsaKeyId = "sso-rsa-key-1";

    /**
     * 用户授权确认有效期（天）
     * 用户授权后，在此期限内无需再次确认
     */
    private Integer consentExpireDays = 365;

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public Long getAccessTokenExpire() {
        return accessTokenExpire;
    }

    public void setAccessTokenExpire(Long accessTokenExpire) {
        this.accessTokenExpire = accessTokenExpire;
    }

    public Long getRefreshTokenExpire() {
        return refreshTokenExpire;
    }

    public void setRefreshTokenExpire(Long refreshTokenExpire) {
        this.refreshTokenExpire = refreshTokenExpire;
    }

    public Long getIdTokenExpire() {
        return idTokenExpire;
    }

    public void setIdTokenExpire(Long idTokenExpire) {
        this.idTokenExpire = idTokenExpire;
    }

    public Long getCodeExpire() {
        return codeExpire;
    }

    public void setCodeExpire(Long codeExpire) {
        this.codeExpire = codeExpire;
    }

    public Boolean getJwtTokenEnabled() {
        return jwtTokenEnabled;
    }

    public void setJwtTokenEnabled(Boolean jwtTokenEnabled) {
        this.jwtTokenEnabled = jwtTokenEnabled;
    }

    public Boolean getOidcEnabled() {
        return oidcEnabled;
    }

    public void setOidcEnabled(Boolean oidcEnabled) {
        this.oidcEnabled = oidcEnabled;
    }

    public String getJwtAlgorithm() {
        return jwtAlgorithm;
    }

    public void setJwtAlgorithm(String jwtAlgorithm) {
        this.jwtAlgorithm = jwtAlgorithm;
    }

    public String getRsaPrivateKeyBase64() {
        return rsaPrivateKeyBase64;
    }

    public void setRsaPrivateKeyBase64(String rsaPrivateKeyBase64) {
        this.rsaPrivateKeyBase64 = rsaPrivateKeyBase64;
    }

    public String getRsaPublicKeyBase64() {
        return rsaPublicKeyBase64;
    }

    public void setRsaPublicKeyBase64(String rsaPublicKeyBase64) {
        this.rsaPublicKeyBase64 = rsaPublicKeyBase64;
    }

    public String getRsaKeyId() {
        return rsaKeyId;
    }

    public void setRsaKeyId(String rsaKeyId) {
        this.rsaKeyId = rsaKeyId;
    }

    public Integer getConsentExpireDays() {
        return consentExpireDays;
    }

    public void setConsentExpireDays(Integer consentExpireDays) {
        this.consentExpireDays = consentExpireDays;
    }
}
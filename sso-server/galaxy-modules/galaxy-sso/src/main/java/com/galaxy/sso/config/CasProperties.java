package com.galaxy.sso.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * CAS配置属性
 *
 * 注意：loginUrl 已移到 SsoFrontendProperties 中统一配置
 *
 * @author galaxy
 */
@Component
@ConfigurationProperties(prefix = "sso.cas")
public class CasProperties {
    /**
     * TGT有效期（秒）
     */
    private Long tgtExpire = 7200L;

    /**
     * ST有效期（秒）
     */
    private Long stExpire = 10L;

    /**
     * PGT有效期（秒），默认2小时
     */
    private Long pgtExpire = 7200L;

    /**
     * PGTIOU有效期（秒），默认30秒（仅用于回调传递）
     */
    private Long pgtIouExpire = 30L;

    /**
     * PT有效期（秒），默认10秒（一次性使用）
     */
    private Long ptExpire = 10L;

    /**
     * 是否启用代理认证
     */
    private Boolean proxyEnabled = true;

    /**
     * PGT回调超时时间（毫秒）
     */
    private Long pgtCallbackTimeout = 5000L;

    public Long getTgtExpire() {
        return tgtExpire;
    }

    public void setTgtExpire(Long tgtExpire) {
        this.tgtExpire = tgtExpire;
    }

    public Long getStExpire() {
        return stExpire;
    }

    public void setStExpire(Long stExpire) {
        this.stExpire = stExpire;
    }

    public Long getPgtExpire() {
        return pgtExpire;
    }

    public void setPgtExpire(Long pgtExpire) {
        this.pgtExpire = pgtExpire;
    }

    public Long getPgtIouExpire() {
        return pgtIouExpire;
    }

    public void setPgtIouExpire(Long pgtIouExpire) {
        this.pgtIouExpire = pgtIouExpire;
    }

    public Long getPtExpire() {
        return ptExpire;
    }

    public void setPtExpire(Long ptExpire) {
        this.ptExpire = ptExpire;
    }

    public Boolean getProxyEnabled() {
        return proxyEnabled;
    }

    public void setProxyEnabled(Boolean proxyEnabled) {
        this.proxyEnabled = proxyEnabled;
    }

    public Long getPgtCallbackTimeout() {
        return pgtCallbackTimeout;
    }

    public void setPgtCallbackTimeout(Long pgtCallbackTimeout) {
        this.pgtCallbackTimeout = pgtCallbackTimeout;
    }
}
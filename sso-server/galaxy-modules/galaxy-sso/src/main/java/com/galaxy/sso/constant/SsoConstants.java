package com.galaxy.sso.constant;

/**
 * SSO常量
 *
 * @author galaxy
 */
public class SsoConstants {

    /**
     * SSO模块名称
     */
    public static final String SSO_MODULE = "galaxy-sso";

    // ========== Redis Key 前缀 ==========

    /**
     * TGT Redis Key前缀
     */
    public static final String TGT_KEY_PREFIX = "sso:tgt:";

    /**
     * ST Redis Key前缀
     */
    public static final String ST_KEY_PREFIX = "sso:st:";

    /**
     * PGT Redis Key前缀
     */
    public static final String PGT_KEY_PREFIX = "sso:pgt:";

    /**
     * PGTIOU Redis Key前缀
     */
    public static final String PGT_IOU_KEY_PREFIX = "sso:pgt:iou:";

    /**
     * PT Redis Key前缀
     */
    public static final String PT_KEY_PREFIX = "sso:pt:";

    /**
     * TGT-PGT关联Key前缀（用于TGT销毁时清理关联的PGT）
     */
    public static final String TGT_PGT_KEY_PREFIX = "sso:tgt:pgt:";

    /**
     * 用户TGT关联Key前缀
     */
    public static final String USER_TGT_KEY_PREFIX = "sso:user_tgt:";

    /**
     * OAuth2 Token Redis Key前缀
     */
    public static final String OAUTH_TOKEN_KEY_PREFIX = "sso:oauth:token:";

    /**
     * OAuth2 Code Redis Key前缀
     */
    public static final String OAUTH_CODE_KEY_PREFIX = "sso:oauth:code:";

    /**
     * OAuth2 Refresh Token Redis Key前缀
     */
    public static final String OAUTH_REFRESH_TOKEN_KEY_PREFIX = "sso:oauth:refresh:";

    /**
     * OAuth2 Token撤销黑名单Key前缀
     * 用于存储已撤销的JWT Token，防止JWT自包含验证绕过撤销检查
     */
    public static final String OAUTH_TOKEN_REVOKED_KEY_PREFIX = "sso:oauth:revoked:";

    /**
     * TGT-应用会话关联Key前缀
     * 用于存储用户在各应用中的会话信息，支持统一退出通知
     */
    public static final String TGT_APPS_KEY_PREFIX = "sso:tgt:apps:";

    // ========== Ticket前缀 ==========

    /**
     * Service Ticket前缀
     */
    public static final String ST_PREFIX = "ST-";

    /**
     * Ticket Granting Ticket前缀
     */
    public static final String TGT_PREFIX = "TGT-";

    /**
     * Proxy Ticket前缀
     */
    public static final String PT_PREFIX = "PT-";

    /**
     * Proxy Granting Ticket前缀
     */
    public static final String PGT_PREFIX = "PGT-";

    /**
     * Proxy Granting Ticket IOU前缀
     */
    public static final String PGT_IOU_PREFIX = "PGTIOU-";

    public static final String SIGNATURE_ALGORITHM = "HS256";

}
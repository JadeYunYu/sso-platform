package com.galaxy.sso.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.galaxy.common.core.converter.StringListConverter;
import com.galaxy.common.mybatis.core.domain.BaseEntity;
import com.galaxy.sso.domain.vo.SsoAppVo;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMapping;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * SSO应用注册对象 sso_app
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sso_app")
@AutoMapper(target = SsoAppVo.class, uses = StringListConverter.class)
public class SsoApp extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应用ID
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 应用编码
     */
    private String appCode;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 应用类型
     */
    private String appType;

    /**
     * 协议类型：cas/oauth2（二选一）
     */
    private String protocol;

    /**
     * 客户端ID
     */
    private String clientId;

    /**
     * 客户端密钥
     */
    private String clientSecret;

    /**
     * CAS服务URL/OAuth2回调地址（JSON数组）
     */
    @AutoMapping(target = "serviceUrlList")
    private String serviceUrls;

    /**
     * 授权范围
     */
    private String scopes;

    /**
     * 应用安全级别
     */
    private String securityLevel;

    /**
     * 是否启用用户同步
     */
    private Integer syncEnabled;

    /**
     * 需要同步的资源类型（JSON数组）
     */
    private String syncResources;

    /**
     * Webhook统一接口地址
     */
    private String syncBaseUrl;

    /**
     * 退出回调地址（SSO退出时通知应用）
     */
    private String logoutUrl;

    /**
     * 应用Logo
     */
    private String logo;

    /**
     * 应用描述
     */
    private String description;

    /**
     * 应用首页URL
     */
    private String homeUrl;

    // ========== CAS配置 ==========

    /**
     * 是否启用单点登出（默认开启）
     */
    private Boolean enableSingleLogout = true;

    // ========== OAuth2配置 ==========

    /**
     * Access Token有效期（秒）
     */
    private Integer accessTokenExpire;

    /**
     * Refresh Token有效期（秒）
     */
    private Integer refreshTokenExpire;

    /**
     * 支持的授权方式（JSON数组）
     */
    private String grantTypes;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    /**
     * 删除标志（0代表存在 1代表删除）
     */
    @TableLogic
    private String delFlag;

}
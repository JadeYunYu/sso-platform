package com.galaxy.sso.domain.bo;

import com.galaxy.common.core.converter.StringListConverter;
import com.galaxy.common.core.validate.AddGroup;
import com.galaxy.common.core.validate.EditGroup;
import com.galaxy.sso.domain.SsoApp;
import io.github.linpeilie.annotations.AutoMapper;
import io.github.linpeilie.annotations.AutoMapping;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * SSO应用业务对象 sso_app
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = SsoApp.class, uses = StringListConverter.class,
    nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public class SsoAppBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应用ID
     */
    @NotNull(message = "应用ID不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 应用编码
     */
    @NotBlank(message = "应用编码不能为空", groups = { AddGroup.class })
    private String appCode;

    /**
     * 应用名称
     */
    @NotBlank(message = "应用名称不能为空", groups = { AddGroup.class, EditGroup.class })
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
     * CAS服务URL/OAuth2回调地址列表
     */
    @AutoMapping(target = "serviceUrls")
    private List<String> serviceUrlList;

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
     * 需要同步的资源类型列表
     */
    private List<String> syncResources;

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
     * 是否启用单点登出
     */
    private Boolean enableSingleLogout;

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
     * 支持的授权方式列表
     */
    private List<String> grantTypes;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

}
package com.galaxy.system.domain.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

/**
 * 登录验证信息
 *
 * @author galaxy
 */
@Data
public class LoginVo {

    /**
     * 授权令牌
     */
    @JsonProperty("access_token")
    private String accessToken;

    /**
     * 刷新令牌
     */
    @JsonProperty("refresh_token")
    private String refreshToken;

    /**
     * 授权令牌 access_token 的有效期
     */
    @JsonProperty("expire_in")
    private Long expireIn;

    /**
     * 刷新令牌 refresh_token 的有效期
     */
    @JsonProperty("refresh_expire_in")
    private Long refreshExpireIn;

    /**
     * 应用id
     */
    @JsonProperty("client_id")
    private String clientId;

    /**
     * 令牌权限
     */
    private String scope;

    /**
     * 用户 openid
     */
    private String openid;

    /**
     * 是否强制修改密码（首次登录或密码过期）
     */
    @JsonProperty("force_change_pwd")
    private Boolean forceChangePwd;

    /**
     * 密码是否即将过期（7天内）
     */
    @JsonProperty("pwd_expiring")
    private Boolean pwdExpiring;

    /**
     * 距离密码过期天数
     */
    @JsonProperty("pwd_expire_days")
    private Integer pwdExpireDays;

}

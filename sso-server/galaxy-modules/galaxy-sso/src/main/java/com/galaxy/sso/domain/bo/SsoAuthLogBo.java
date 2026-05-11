package com.galaxy.sso.domain.bo;

import com.galaxy.common.mybatis.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * SSO认证日志查询条件对象
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SsoAuthLogBo extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 用户名
     */
    private String username;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用编码
     */
    private String appCode;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 认证类型
     */
    private String authType;

    /**
     * 协议
     */
    private String protocol;

    /**
     * 状态
     */
    private String status;

    /**
     * TGT ID
     */
    private String tgtId;

}
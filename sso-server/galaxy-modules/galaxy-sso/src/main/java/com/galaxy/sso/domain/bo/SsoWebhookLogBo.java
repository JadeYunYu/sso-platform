package com.galaxy.sso.domain.bo;

import com.galaxy.common.mybatis.core.domain.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * Webhook推送日志业务对象
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SsoWebhookLogBo extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志ID
     */
    private Long id;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 事件类型
     */
    private String eventType;

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 资源ID
     */
    private Long resourceId;

    /**
     * 资源名称
     */
    private String resourceName;

    /**
     * 是否成功
     */
    private Integer success;

}
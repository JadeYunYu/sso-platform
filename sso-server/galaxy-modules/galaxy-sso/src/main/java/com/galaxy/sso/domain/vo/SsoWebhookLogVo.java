package com.galaxy.sso.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Webhook推送日志视图对象
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = com.galaxy.sso.domain.SsoWebhookLog.class)
public class SsoWebhookLogVo implements Serializable {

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
     * Webhook地址
     */
    private String webhookUrl;

    /**
     * 请求体
     */
    private String requestBody;

    /**
     * 响应状态码
     */
    private Integer responseCode;

    /**
     * 响应体
     */
    private String responseBody;

    /**
     * 是否成功
     */
    private Integer success;

    /**
     * 错误信息
     */
    private String errorMsg;

    /**
     * 耗时(毫秒)
     */
    private Integer durationMs;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

}
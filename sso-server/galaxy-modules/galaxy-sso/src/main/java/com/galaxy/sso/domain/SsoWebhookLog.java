package com.galaxy.sso.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Webhook推送日志对象 sso_webhook_log
 *
 * @author galaxy
 */
@Data
@TableName("sso_webhook_log")
public class SsoWebhookLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日志ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    // ========== 应用信息 ==========

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用名称
     */
    private String appName;

    // ========== 事件信息 ==========

    /**
     * 事件类型(CREATED/UPDATED/DELETED)
     */
    private String eventType;

    /**
     * 资源类型(USER/DEPT)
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

    // ========== 请求信息 ==========

    /**
     * Webhook地址
     */
    private String webhookUrl;

    /**
     * 请求体
     */
    private String requestBody;

    // ========== 响应信息 ==========

    /**
     * 响应状态码
     */
    private Integer responseCode;

    /**
     * 响应体
     */
    private String responseBody;

    // ========== 结果信息 ==========

    /**
     * 是否成功(0失败/1成功)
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
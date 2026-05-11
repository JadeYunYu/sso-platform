package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Webhook失败日志简要视图对象
 *
 * @author galaxy
 */
@Data
public class WebhookFailLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 推送时间
     */
    private LocalDateTime pushTime;

    /**
     * 错误信息
     */
    private String errorMsg;

}
package com.galaxy.common.sse.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * SSE通知消息BO
 *
 * @author galaxy
 */
@Data
public class SseNotifyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 消息标题
     */
    private String title;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 消息类型：ALARM-告警, NOTICE-通知, TASK-任务
     */
    private String type;

    /**
     * 业务跳转地址
     */
    private String bizUrl;

    /**
     * 创建通知消息
     */
    public static SseNotifyBo create(String title, String content, String type, String bizUrl) {
        SseNotifyBo bo = new SseNotifyBo();
        bo.setTitle(title);
        bo.setContent(content);
        bo.setType(type);
        bo.setBizUrl(bizUrl);
        return bo;
    }
}
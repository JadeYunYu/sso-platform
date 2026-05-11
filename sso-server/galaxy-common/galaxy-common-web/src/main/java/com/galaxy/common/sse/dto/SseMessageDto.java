package com.galaxy.common.sse.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * SSE消息DTO
 *
 * @author galaxy
 */
@Data
public class SseMessageDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 需要推送到的用户ID列表
     */
    private List<Long> userIds;

    /**
     * 需要发送的消息（JSON格式）
     */
    private String message;
}

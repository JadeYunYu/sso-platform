package com.galaxy.common.web.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 网关变更消息DTO
 * 用于galaxy-ecms和galaxy-collection之间的服务间通信
 *
 * @author energy
 */
@Data
public class GatewayMqttMessageDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 操作类型: ADD, UPDATE, DELETE
     */
    private String action;

    /**
     * 网关ID
     */
    private Long gatewayId;

    /**
     * 网关编码
     */
    private String gatewayCode;

    /**
     * 协议类型
     */
    private String protocolType;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    /**
     * 连接配置JSON
     */
    private String connectionConfig;

}
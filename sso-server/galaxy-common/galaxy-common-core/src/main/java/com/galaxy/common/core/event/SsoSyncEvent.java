package com.galaxy.common.core.event;

import com.galaxy.common.core.enums.EventType;
import com.galaxy.common.core.enums.ResourceType;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * SSO同步事件
 * 用于跨模块通知资源数据变更，触发Webhook推送
 *
 * @author galaxy
 */
@Getter
public class SsoSyncEvent {

    /**
     * 事件类型（CREATED/UPDATED/DELETED）
     */
    private final EventType eventType;

    /**
     * 资源类型（USER/DEPT）
     */
    private final ResourceType resourceType;

    /**
     * 资源ID
     */
    private final Long resourceId;

    /**
     * 资源名称（用户名/部门名）
     */
    private final String resourceName;

    /**
     * 资源详细数据
     */
    private final Map<String, Object> data;

    /**
     * 事件时间
     */
    private final LocalDateTime timestamp;

    public SsoSyncEvent(EventType eventType, ResourceType resourceType,
                        Long resourceId, String resourceName, Map<String, Object> data) {
        this.eventType = eventType;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.resourceName = resourceName;
        this.data = data;
        this.timestamp = LocalDateTime.now();
    }
}
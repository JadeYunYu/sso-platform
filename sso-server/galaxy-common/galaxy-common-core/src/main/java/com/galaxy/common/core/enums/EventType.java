package com.galaxy.common.core.enums;

import lombok.Getter;

/**
 * 事件类型枚举
 *
 * @author galaxy
 */
@Getter
public enum EventType {

    /**
     * 创建
     */
    CREATED("created", "创建"),

    /**
     * 更新
     */
    UPDATED("updated", "更新"),

    /**
     * 删除
     */
    DELETED("deleted", "删除");

    private final String code;
    private final String name;

    EventType(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
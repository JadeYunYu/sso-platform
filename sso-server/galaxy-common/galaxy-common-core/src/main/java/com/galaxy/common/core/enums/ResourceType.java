package com.galaxy.common.core.enums;

import lombok.Getter;

/**
 * 资源类型枚举
 *
 * @author galaxy
 */
@Getter
public enum ResourceType {

    /**
     * 用户
     */
    USER("user", "用户"),

    /**
     * 部门
     */
    DEPT("dept", "部门");

    private final String code;
    private final String name;

    ResourceType(String code, String name) {
        this.code = code;
        this.name = name;
    }
}
package com.galaxy.sso.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 * @author liyy
 * @date: 2026/5/6 16:18
 * @since 0.0.1
 */
@Getter
@AllArgsConstructor
public enum AuthLevel {
    L1("L1","基础认证"),

    L2("L2","增强认证"),

    L3("L3","强认证"),

    L4("L4","最高认证");

    private final String code;
    private final String desc;
}

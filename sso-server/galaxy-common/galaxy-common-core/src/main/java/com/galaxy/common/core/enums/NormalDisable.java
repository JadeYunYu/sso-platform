package com.galaxy.common.core.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 * @author liyy
 * @date: 2026/4/17 13:53
 * @since 0.0.1
 */
@Getter
@AllArgsConstructor
public enum NormalDisable {

    NORMAL("0","正常"),
    DISABLE("1","停用");

    private String code;
    private String name;
}

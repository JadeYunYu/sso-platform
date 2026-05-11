package com.galaxy.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 * @author liyy
 * @date: 2026/3/18 17:05
 * @since 0.0.1
 */

@Getter
@AllArgsConstructor
public enum BizTypeEnum {

    NOTICE("notice","通知");
    private final String code;
    private final String desc;
}

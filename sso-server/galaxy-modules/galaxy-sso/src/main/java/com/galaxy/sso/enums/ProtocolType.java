package com.galaxy.sso.enums;

import lombok.Getter;

/**
 *
 * @author liyy
 * @date: 2026/5/6 15:50
 * @since 0.0.1
 */
@Getter
public enum ProtocolType {
    cas,
    oauth2,
    /**
     * 直接登录
     */
    direct
}

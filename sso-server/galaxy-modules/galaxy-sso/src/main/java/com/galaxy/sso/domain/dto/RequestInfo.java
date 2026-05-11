package com.galaxy.sso.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 请求信息DTO
 * 用于在异步日志记录时传递请求上下文信息
 *
 * @author galaxy
 */
@Data
public class RequestInfo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * IP地址
     */
    private String ipaddr;

    /**
     * 登录地点
     */
    private String loginLocation;

    /**
     * 浏览器
     */
    private String browser;

    /**
     * 操作系统
     */
    private String os;

    /**
     * 设备类型
     */
    private String deviceType;

}
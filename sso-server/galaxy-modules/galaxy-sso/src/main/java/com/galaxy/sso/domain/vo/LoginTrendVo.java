package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 登录趋势视图对象
 *
 * @author galaxy
 */
@Data
public class LoginTrendVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 日期（格式：MM-dd）
     */
    private String date;

    /**
     * 成功登录次数
     */
    private Long success;

    /**
     * 失败登录次数
     */
    private Long fail;

}
package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 应用登录排行视图对象
 *
 * @author galaxy
 */
@Data
public class AppRankVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排名
     */
    private Integer rank;

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 登录次数
     */
    private Long loginCount;

}
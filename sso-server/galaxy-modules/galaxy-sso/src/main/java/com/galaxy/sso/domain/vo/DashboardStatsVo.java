package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * Dashboard统计数据视图对象
 *
 * @author galaxy
 */
@Data
public class DashboardStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    // ========== 核心统计 ==========

    /**
     * 用户总数
     */
    private Long userCount;

    /**
     * 应用总数
     */
    private Long appCount;

    /**
     * 活跃会话数
     */
    private Long activeSessionCount;

    /**
     * 今日登录总数
     */
    private Long todayLoginCount;

    /**
     * 今日成功登录
     */
    private Long todayLoginSuccess;

    /**
     * 今日失败登录
     */
    private Long todayLoginFail;

    // ========== 登录趋势 ==========

    /**
     * 近7天登录趋势
     */
    private List<LoginTrendVo> loginTrendData;

    // ========== Webhook同步状态 ==========

    /**
     * Webhook同步统计
     */
    private WebhookStatsVo webhookStats;

}
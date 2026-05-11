package com.galaxy.sso.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * Webhook同步状态视图对象
 *
 * @author galaxy
 */
@Data
public class WebhookStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 今日推送总数
     */
    private Long todayPush;

    /**
     * 成功推送数
     */
    private Long successCount;

    /**
     * 失败推送数
     */
    private Long failCount;

    /**
     * 成功率（百分比）
     */
    private Double successRate;

    /**
     * 最近失败日志（最多2条）
     */
    private List<WebhookFailLogVo> recentFailLogs;

}
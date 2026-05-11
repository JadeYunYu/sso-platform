package com.galaxy.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 未读消息数量视图对象
 *
 * @author galaxy
 */
@Data
public class UnreadCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 总未读数量
     */
    private Long total;

    /**
     * 告警类型未读数量
     */
    private Long alarm;

    /**
     * 通知类型未读数量
     */
    private Long notice;

    /**
     * 任务类型未读数量
     */
    private Long task;

    /**
     * 审核类型未读数量
     */
    private Long review;

    public UnreadCountVo() {
        this.total = 0L;
        this.alarm = 0L;
        this.notice = 0L;
        this.task = 0L;
        this.review = 0L;
    }

}
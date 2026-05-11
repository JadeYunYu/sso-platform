package com.galaxy.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.galaxy.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;


/**
 * 通知公告表 sys_notice
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_notice")
public class SysNotice extends BaseEntity {

    /**
     * 公告ID
     */
    @TableId(value = "notice_id")
    private Long noticeId;

    /**
     * 公告标题
     */
    private String noticeTitle;

    /**
     * 公告类型（1通知 2公告）
     */
    private String noticeType;

    /**
     * 公告内容
     */
    private String noticeContent;

    /**
     * 摘要/简介
     */
    private String summary;

    /**
     * 公告状态（0草稿 1已发布 2已撤回）
     */
    private String status;

    /**
     * 是否置顶（0否 1是）
     */
    private Integer isTop;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 生效时间
     */
    private LocalDateTime effectiveTime;

    /**
     * 失效时间
     */
    private LocalDateTime expireTime;

    /**
     * 阅读量
     */
    private Integer viewCount;

    /**
     * 发布来源
     */
    private String source;

    /**
     * 目标部门ID列表（逗号分隔）
     */
    private String targetDept;

    /**
     * 目标角色ID列表（逗号分隔）
     */
    private String targetRole;

    /**
     * 标签（逗号分隔）
     */
    private String tags;

    /**
     * 备注
     */
    private String remark;

}
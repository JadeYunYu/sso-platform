package com.galaxy.system.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import com.galaxy.common.translation.annotation.Translation;
import com.galaxy.common.translation.constant.TransConstant;
import com.galaxy.system.domain.SysNotice;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.List;


/**
 * 通知公告视图对象 sys_notice
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = SysNotice.class)
public class SysNoticeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 公告ID
     */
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
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    /**
     * 生效时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime effectiveTime;

    /**
     * 失效时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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
     * 目标部门名称列表
     */
    private String targetDeptName;

    /**
     * 目标角色ID列表（逗号分隔）
     */
    private String targetRole;

    /**
     * 目标角色名称列表
     */
    private String targetRoleName;

    /**
     * 标签（逗号分隔）
     */
    private String tags;

    /**
     * 标签列表
     */
    private List<String> tagList;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建者
     */
    private Long createBy;

    /**
     * 创建人名称
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    /**
     * 创建时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    /**
     * 附件列表
     */
    private List<SysOssVo> attachments;

    /**
     * 当前用户是否已读
     */
    private Boolean isRead;

}
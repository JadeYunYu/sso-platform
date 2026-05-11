package com.galaxy.system.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.galaxy.common.core.xss.Xss;
import com.galaxy.common.mybatis.core.domain.BaseEntity;
import com.galaxy.system.domain.SysNotice;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.format.annotation.DateTimeFormat;
import java.util.List;

/**
 * 通知公告业务对象 sys_notice
 *
 * @author galaxy
 */

@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SysNotice.class, reverseConvertGenerate = false)
public class SysNoticeBo extends BaseEntity {

    /**
     * 公告ID
     */
    private Long noticeId;

    /**
     * 公告标题
     */
    @Xss(message = "公告标题不能包含脚本字符")
    @NotBlank(message = "公告标题不能为空")
    @Size(min = 0, max = 50, message = "公告标题不能超过{max}个字符")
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
    @Size(min = 0, max = 500, message = "摘要不能超过{max}个字符")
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
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime publishTime;

    /**
     * 生效时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime effectiveTime;

    /**
     * 失效时间
     */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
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

    /**
     * 创建人名称
     */
    private String createByName;

    /**
     * 附件OSS ID列表
     */
    private List<Long> ossIds;

}
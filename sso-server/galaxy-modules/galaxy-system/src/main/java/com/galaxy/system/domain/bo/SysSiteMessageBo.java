package com.galaxy.system.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.galaxy.common.mybatis.core.domain.BaseEntity;
import com.galaxy.system.domain.SysSiteMessage;

/**
 * 站内信业务对象 sys_site_message
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SysSiteMessage.class, reverseConvertGenerate = false)
public class SysSiteMessageBo extends BaseEntity {

    /**
     * 消息ID
     */
    private Long messageId;

    /**
     * 接收用户ID
     */
    private Long userId;

    /**
     * 消息标题
     */
    @NotBlank(message = "消息标题不能为空")
    @Size(min = 0, max = 200, message = "消息标题不能超过{max}个字符")
    private String title;

    /**
     * 消息内容
     */
    @Size(min = 0, max = 1000, message = "消息内容不能超过{max}个字符")
    private String content;

    /**
     * 消息类型(ALARM/NOTICE/TASK/REVIEW)
     */
    @NotBlank(message = "消息类型不能为空")
    private String messageType;

    /**
     * 业务类型
     */
    private String bizType;

    /**
     * 业务ID
     */
    private Long bizId;

    /**
     * 业务跳转路径
     */
    private String bizUrl;

    /**
     * 是否已读(0=未读 1=已读)
     */
    private String isRead;

}
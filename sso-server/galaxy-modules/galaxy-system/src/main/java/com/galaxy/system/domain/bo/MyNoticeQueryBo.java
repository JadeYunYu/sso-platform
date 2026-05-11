package com.galaxy.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 我的公告查询业务对象
 *
 * @author galaxy
 */
@Data
public class MyNoticeQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前用户ID
     */
    private Long userId;

    /**
     * 当前用户部门ID
     */
    private Long deptId;

    /**
     * 当前用户角色ID列表
     */
    private List<Long> roleIds;

    /**
     * 是否超管
     */
    private Boolean isSuperAdmin;

    /**
     * 公告标题（模糊查询）
     */
    private String noticeTitle;

    /**
     * 公告类型
     */
    private String noticeType;

    /**
     * 发布来源
     */
    private String source;

}
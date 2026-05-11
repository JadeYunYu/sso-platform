package com.galaxy.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.galaxy.common.mybatis.core.domain.BaseEntity;

/**
 * 附件关联对象 sys_oss_ref
 *
 * @author galaxy
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_oss_ref")
public class SysOssRef extends BaseEntity {

    /**
     * 主键ID
     */
    @TableId(value = "ref_id")
    private Long refId;

    /**
     * OSS对象ID
     */
    private Long ossId;

    /**
     * 业务类型（如：device/order/contract）
     */
    private String bizType;

    /**
     * 业务对象ID
     */
    private Long bizId;

    /**
     * 排序序号
     */
    private Integer sortOrder;

    /**
     * 删除标志（0代表存在 2代表删除）
     */
    @TableLogic
    private String delFlag;

}
package com.galaxy.system.domain.bo;

import com.galaxy.common.core.validate.AddGroup;
import com.galaxy.common.core.validate.EditGroup;
import com.galaxy.system.domain.SysOssRef;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 附件关联业务对象 sys_oss_ref
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = SysOssRef.class, reverseConvertGenerate = false)
public class SysOssRefBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @NotNull(message = "主键ID不能为空", groups = {EditGroup.class})
    private Long refId;

    /**
     * OSS对象ID
     */
    @NotNull(message = "OSS对象ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long ossId;

    /**
     * 业务类型（如：device/order/contract）
     */
    @NotBlank(message = "业务类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String bizType;

    /**
     * 业务对象ID
     */
    @NotNull(message = "业务对象ID不能为空", groups = {AddGroup.class, EditGroup.class})
    private Long bizId;

    /**
     * 排序序号
     */
    private Integer sortOrder;

}
package com.galaxy.system.domain.vo;

import cn.idev.excel.annotation.ExcelProperty;
import com.galaxy.system.domain.SysOssRef;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 附件关联视图对象 sys_oss_ref
 *
 * @author galaxy
 */
@Data
@AutoMapper(target = SysOssRef.class)
public class SysOssRefVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @ExcelProperty(value = "主键ID")
    private Long refId;

    /**
     * OSS对象ID
     */
    @ExcelProperty(value = "OSS对象ID")
    private Long ossId;

    /**
     * 业务类型
     */
    @ExcelProperty(value = "业务类型")
    private String bizType;

    /**
     * 业务对象ID
     */
    @ExcelProperty(value = "业务对象ID")
    private Long bizId;

    /**
     * 排序序号
     */
    @ExcelProperty(value = "排序序号")
    private Integer sortOrder;

    /**
     * 创建时间
     */
    @ExcelProperty(value = "创建时间")
    private LocalDateTime createTime;

    // ========== 扩展字段 ==========

    /**
     * 文件名（来自 sys_oss）
     */
    private String fileName;

    /**
     * 原始文件名（来自 sys_oss）
     */
    private String originalName;

    /**
     * 文件URL（来自 sys_oss）
     */
    private String url;

    /**
     * 文件后缀（来自 sys_oss）
     */
    private String fileSuffix;

}

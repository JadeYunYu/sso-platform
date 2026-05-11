package com.galaxy.system.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 角色应用关联表 sys_role_app
 *
 * @author galaxy
 */
@Data
@TableName("sys_role_app")
public class SysRoleApp {

    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 角色ID
     */
    private Long roleId;

    /**
     * 应用ID
     */
    private Long appId;

}
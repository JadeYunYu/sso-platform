package com.galaxy.system.mapper;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.galaxy.common.mybatis.core.mapper.BaseMapperPlus;
import com.galaxy.system.domain.SysRoleApp;

import java.util.List;

/**
 * 角色与应用关联表 数据层
 *
 * @author galaxy
 */
public interface SysRoleAppMapper extends BaseMapperPlus<SysRoleApp, SysRoleApp> {

    /**
     * 根据角色ID查询关联的应用ID列表
     *
     * @param roleId 角色ID
     * @return 应用ID列表
     */
    default List<Long> selectAppIdsByRoleId(Long roleId) {
        return this.selectObjs(new LambdaQueryWrapper<SysRoleApp>()
            .select(SysRoleApp::getAppId).eq(SysRoleApp::getRoleId, roleId)
        );
    }

    /**
     * 根据角色ID删除关联
     *
     * @param roleId 角色ID
     */
    default void deleteByRoleId(Long roleId) {
        this.delete(new LambdaQueryWrapper<SysRoleApp>().eq(SysRoleApp::getRoleId, roleId));
    }

    /**
     * 根据应用ID删除关联
     *
     * @param appId 应用ID
     */
    default void deleteByAppId(Long appId) {
        this.delete(new LambdaQueryWrapper<SysRoleApp>().eq(SysRoleApp::getAppId, appId));
    }

}
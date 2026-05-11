package com.galaxy.common.core.service;

import java.util.Set;

/**
 * 用户权限处理
 *
 * @author galaxy
 */
public interface PermissionService {

    /**
     * 获取角色数据权限
     *
     * @param userId  用户id
     * @return 角色权限信息
     */
    Set<String> getRolePermission(Long userId);

}

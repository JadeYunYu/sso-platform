package com.galaxy.common.satoken.core.service;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.galaxy.common.core.constant.SystemConstants;
import com.galaxy.common.core.domain.model.LoginUser;
import com.galaxy.common.core.enums.UserType;
import com.galaxy.common.core.exception.ServiceException;
import com.galaxy.common.core.service.PermissionService;
import com.galaxy.common.core.utils.SpringUtils;
import com.galaxy.common.core.utils.StringUtils;
import com.galaxy.common.satoken.utils.LoginHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * sa-token 权限管理实现类
 *
 * @author galaxy
 */
public class SaPermissionImpl implements StpInterface {

    /**
     * SSO管理后台允许访问的角色列表（除超级管理员外）
     */
    private static final List<String> SSO_ADMIN_ROLES = List.of("sso_admin");

    /**
     * 获取权限列表
     * SSO管理后台：超级管理员(userId=1) 或 sso_admin 角色可操作
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (ObjectUtil.isNull(loginUser) || !loginUser.getLoginId().equals(loginId)) {
            PermissionService permissionService = getPermissionService();
            if (ObjectUtil.isNotNull(permissionService)) {
                List<String> list = StringUtils.splitList(loginId.toString(), ":");
                return new ArrayList<>(permissionService.getRolePermission(Long.parseLong(list.get(1))));
            } else {
                throw new ServiceException("PermissionService 实现类不存在");
            }
        }
        UserType userType = UserType.getUserType(loginUser.getUserType());
        if (userType == UserType.APP_USER) {
            // 其他端 自行根据业务编写
        }
        // 超级管理员(userId=1) 直接放行
        if (SystemConstants.SUPER_ADMIN_ID.equals(loginUser.getUserId())) {
            return List.of("*:*:*");
        }
        // SSO管理后台权限控制：检查是否有 sso_admin 角色
        if (CollUtil.isNotEmpty(loginUser.getRolePermission())) {
            boolean hasSsoAdminRole = loginUser.getRolePermission().stream()
                .anyMatch(SSO_ADMIN_ROLES::contains);
            if (hasSsoAdminRole) {
                return List.of("*:*:*");
            }
        }
        return new ArrayList<>();
    }

    /**
     * 获取角色权限列表
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        if (ObjectUtil.isNull(loginUser) || !loginUser.getLoginId().equals(loginId)) {
            PermissionService permissionService = getPermissionService();
            if (ObjectUtil.isNotNull(permissionService)) {
                List<String> list = StringUtils.splitList(loginId.toString(), ":");
                return new ArrayList<>(permissionService.getRolePermission(Long.parseLong(list.get(1))));
            } else {
                throw new ServiceException("PermissionService 实现类不存在");
            }
        }
        UserType userType = UserType.getUserType(loginUser.getUserType());
        if (userType == UserType.APP_USER) {
            // 其他端 自行根据业务编写
        }
        if (CollUtil.isNotEmpty(loginUser.getRolePermission())) {
            // SYS_USER 默认返回权限
            return new ArrayList<>(loginUser.getRolePermission());
        } else {
            return new ArrayList<>();
        }
    }

    private PermissionService getPermissionService() {
        try {
            return SpringUtils.getBean(PermissionService.class);
        } catch (Exception e) {
            return null;
        }
    }

}

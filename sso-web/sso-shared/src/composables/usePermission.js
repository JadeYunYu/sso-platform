import { computed } from 'vue'

// 所有权限标识
const ALL_PERMISSION = '*:*:*'

// 超级管理员角色
const SUPER_ADMIN = 'admin'

/**
 * 验证用户是否具备某权限
 * @param {String} permission 权限标识
 * @param {Array} userPermissions 用户权限列表
 * @returns {Boolean}
 */
export function authPermission(permission, userPermissions) {
  if (permission && permission.length > 0) {
    return userPermissions.some(v => {
      return ALL_PERMISSION === v || v === permission
    })
  }
  return false
}

/**
 * 验证用户是否含有指定权限，只需包含其中一个
 * @param {Array} permissions 权限数组
 * @param {Array} userPermissions 用户权限列表
 * @returns {Boolean}
 */
export function hasPermissionOr(permissions, userPermissions) {
  return permissions.some(item => authPermission(item, userPermissions))
}

/**
 * 验证用户是否含有指定权限，必须全部拥有
 * @param {Array} permissions 权限数组
 * @param {Array} userPermissions 用户权限列表
 * @returns {Boolean}
 */
export function hasPermissionAnd(permissions, userPermissions) {
  return permissions.every(item => authPermission(item, userPermissions))
}

/**
 * 验证用户是否具备某角色
 * @param {String} role 角色标识
 * @param {Array} userRoles 用户角色列表
 * @returns {Boolean}
 */
export function authRole(role, userRoles) {
  if (role && role.length > 0) {
    return userRoles.some(v => {
      return SUPER_ADMIN === v || v === role
    })
  }
  return false
}

/**
 * 验证用户是否含有指定角色，只需包含其中一个
 * @param {Array} roles 角色数组
 * @param {Array} userRoles 用户角色列表
 * @returns {Boolean}
 */
export function hasRoleOr(roles, userRoles) {
  return roles.some(item => authRole(item, userRoles))
}

/**
 * 验证用户是否含有指定角色，必须全部拥有
 * @param {Array} roles 角色数组
 * @param {Array} userRoles 用户角色列表
 * @returns {Boolean}
 */
export function hasRoleAnd(roles, userRoles) {
  return roles.every(item => authRole(item, userRoles))
}

/**
 * 权限管理 Composable
 * 需要传入用户store或用户权限/角色数据
 *
 * 用法：
 * const { hasPermission, hasRole, isSuperAdmin } = usePermission(userStore)
 *
 * // 或直接传入权限/角色数据
 * const { hasPermission, hasRole } = usePermission(permissions, roles)
 */
export function usePermission(storeOrPermissions, rolesData) {
  let permissions, roles

  // 判断传入的是store还是权限数组
  if (storeOrPermissions && typeof storeOrPermissions === 'object') {
    // 如果有permissions属性，认为是store
    if ('permissions' in storeOrPermissions) {
      permissions = computed(() => storeOrPermissions.permissions || [])
      roles = computed(() => storeOrPermissions.roles || [])
    } else {
      // 否则认为是权限数组
      permissions = computed(() => storeOrPermissions || [])
      roles = computed(() => rolesData || [])
    }
  } else {
    permissions = computed(() => [])
    roles = computed(() => [])
  }

  /**
   * 检查是否拥有指定权限
   * @param {String|Array} permission 权限标识或数组
   * @param {String} mode 检查模式：'some'(满足任一) 或 'every'(满足全部)
   * @returns {Boolean}
   */
  function hasPermission(permission, mode = 'some') {
    if (!permission) return false

    const permissionArr = Array.isArray(permission) ? permission : [permission]

    // 超级权限直接返回 true
    if (permissions.value.includes(ALL_PERMISSION)) return true

    if (mode === 'every') {
      return permissionArr.every(p => permissions.value.includes(p))
    }
    return permissionArr.some(p => permissions.value.includes(p))
  }

  /**
   * 检查是否拥有指定角色
   * @param {String|Array} role 角色标识或数组
   * @param {String} mode 检查模式：'some'(满足任一) 或 'every'(满足全部)
   * @returns {Boolean}
   */
  function hasRole(role, mode = 'some') {
    if (!role) return false

    const roleArr = Array.isArray(role) ? role : [role]

    // 超级管理员直接返回 true
    if (roles.value.includes(SUPER_ADMIN)) return true

    if (mode === 'every') {
      return roleArr.every(r => roles.value.includes(r))
    }
    return roleArr.some(r => roles.value.includes(r))
  }

  /**
   * 检查是否是超级管理员
   * @returns {Boolean}
   */
  function isSuperAdmin() {
    return roles.value.includes(SUPER_ADMIN)
  }

  return {
    permissions,
    roles,
    hasPermission,
    hasRole,
    isSuperAdmin
  }
}
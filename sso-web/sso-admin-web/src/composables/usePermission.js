import { computed } from 'vue'
import useUserStore from '@/store/modules/user'

// 所有权限标识
const ALL_PERMISSION = '*:*:*'

/**
 * 验证用户是否具备某权限
 * @param {String} permission 权限标识
 * @returns {Boolean}
 */
export function authPermission(permission) {
  const permissions = useUserStore().permissions || []
  if (permission && permission.length > 0) {
    return permissions.some(v => {
      return ALL_PERMISSION === v || v === permission
    })
  }
  return false
}

/**
 * 验证用户是否含有指定权限，只需包含其中一个
 * @param {Array} permissions 权限数组
 * @returns {Boolean}
 */
export function hasPermissionOr(permissions) {
  return permissions.some(item => authPermission(item))
}

/**
 * 验证用户是否含有指定权限，必须全部拥有
 * @param {Array} permissions 权限数组
 * @returns {Boolean}
 */
export function hasPermissionAnd(permissions) {
  return permissions.every(item => authPermission(item))
}

/**
 * 权限管理 Composable
 *
 * 用法：
 * const { hasPermission } = usePermission()
 *
 * // 检查单个权限
 * if (hasPermission('system:user:add')) { ... }
 *
 * // 检查多个权限（满足任一）
 * if (hasPermission(['system:user:add', 'system:user:edit'])) { ... }
 */
export function usePermission() {
  const userStore = useUserStore()

  // 当前用户权限列表
  const permissions = computed(() => userStore.permissions || [])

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

  return {
    permissions,
    hasPermission
  }
}
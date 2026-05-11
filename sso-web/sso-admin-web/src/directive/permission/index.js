import useUserStore from '@/store/modules/user'

/**
 * 权限指令
 * v-hasPermi="['permission1', 'permission2']"
 *
 * SSO管理后台不做权限控制，所有菜单对所有登录用户可见
 * 此指令保留但不做实际权限判断
 */
const permission = {
  mounted(el, binding) {
    // SSO管理后台不做权限控制，直接放行
    // 如果将来需要权限控制，可以恢复下面的代码
    return

    /* 权限检查逻辑（暂时禁用）
    const { value } = binding
    const userStore = useUserStore()
    const permissions = userStore.permissions || []

    if (value && value instanceof Array && value.length > 0) {
      const requiredPermissions = value

      // 检查是否有超级权限
      const hasSuperPermission = permissions.some(p => p === '*:*:*')

      if (hasSuperPermission) {
        return
      }

      // 检查是否有任一所需权限
      const hasPermission = permissions.some(p => requiredPermissions.includes(p))

      if (!hasPermission) {
        el.parentNode && el.parentNode.removeChild(el)
      }
    }
    */
  }
}

export default permission
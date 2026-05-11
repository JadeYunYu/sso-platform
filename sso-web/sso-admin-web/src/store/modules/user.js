import { createUserStore } from 'sso-shared/store'

/**
 * 用户状态管理
 * 使用 shared 中的 createUserStore 工厂函数创建
 * SSO管理后台需要 roles 字段用于权限控制
 */
const useUserStore = createUserStore({ includePermissions: true })

export default useUserStore
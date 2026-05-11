import { createUserStore } from 'sso-shared/store'

/**
 * 用户状态管理
 * 使用 shared 中的 createUserStore 工厂函数创建
 * sso-user-web 不需要 permissions 字段
 */
const useUserStore = createUserStore({ includePermissions: false })

export default useUserStore
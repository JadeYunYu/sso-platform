import { ref } from 'vue'
import { getToken, setToken, removeToken, getTgt, setTgt, removeTgt, clearSsoCredentials } from '../../utils/auth'
import { getUserInfo } from '../../api/user'
import { ssoLogout } from '../../api/sso'
import { isHttp, isEmpty } from '../../utils/validate'
import defAva from '../../assets/images/profile.jpeg'

/**
 * 创建用户 Store 的工厂函数
 * 可以被 sso-user-web 和 sso-admin-web 共用
 *
 * @param {Object} options 配置选项
 * @param {boolean} options.includePermissions 是否包含permissions字段（admin需要）
 * @returns {Function} Pinia Store 定义函数
 */
export default function createUserStore(options = {}) {
  const { includePermissions = false } = options

  return defineStore('user', () => {
    // Token 状态
    const token = ref(getToken() || '')
    const tgt = ref(getTgt() || '')

    // 用户信息（合并为一个对象，直接使用后端字段名）
    const userInfo = ref({
      userId: '',
      userName: '',
      nickName: '',
      avatar: '',
      phonenumber: '',
      email: '',
      deptId: '',
      deptName: ''
    })

    // 认证级别
    const authLevel = ref('L1')

    // admin-web 需要的额外字段
    const permissions = ref([])

    // 设置Token
    function setTokenAction(newToken) {
      token.value = newToken
      setToken(newToken)
    }

    // 设置TGT
    function setTgtAction(newTgt) {
      tgt.value = newTgt
      setTgt(newTgt)
    }

    // 获取用户信息
    async function getUserInfoAction() {
      try {
        const res = await getUserInfo()
        if (res.code === 200) {
          const data = res.data
          // API 返回结构：{ user: SysUserVo, roles: Set<String> }
          const user = data.user || {}
          userInfo.value = {
            userId: user.userId || '',
            userName: user.userName || '',
            nickName: user.nickName || '',
            avatar: user.avatar || '',
            phonenumber: user.phonenumber || '',
            email: user.email || '',
            deptId: user.deptId || '',
            deptName: user.deptName || ''
          }

          // 处理头像
          let avatarUrl = user.avatar || ''
          if (!isHttp(avatarUrl)) {
            userInfo.value.avatar = isEmpty(avatarUrl) ? defAva : import.meta.env.VITE_APP_BASE_API + avatarUrl
          }

          if (includePermissions) {
            permissions.value = data.roles || []
          }
          authLevel.value = user.authLevel || 'L1'
          return userInfo.value
        }
        return null
      } catch (error) {
        console.error('获取用户信息失败:', error)
        throw error
      }
    }

    // 登出
    async function logoutAction() {
      try {
        // 1. 先调用后端登出接口（传递 tgtId）
        // 后端会销毁 Sa-Token session、TGT 和关联的 ST
        const tgtId = getTgt()
        if (tgtId) {
          await ssoLogout({ tgtId })
        }
      } catch (error) {
        console.error('后端登出失败:', error)
        // 即使后端失败，也继续清除本地凭证
      }

      // 2. 清除本地状态
      token.value = ''
      tgt.value = ''
      userInfo.value = {
        userId: '',
        userName: '',
        nickName: '',
        avatar: '',
        phonenumber: '',
        email: '',
        deptId: '',
        deptName: ''
      }
      permissions.value = []
      authLevel.value = 'L1'

      // 3. 清除存储
      clearSsoCredentials()
    }

    // 返回状态和方法
    const baseState = {
      token,
      tgt,
      userInfo,
      authLevel,
      setTokenAction,
      setTgtAction,
      getUserInfoAction,
      logoutAction
    }

    if (includePermissions) {
      return { ...baseState, permissions }
    }

    return baseState
  })
}
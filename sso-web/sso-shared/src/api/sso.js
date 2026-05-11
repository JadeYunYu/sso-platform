import request from '../utils/request'

/**
 * SSO统一登录API
 * 支持三种登录模式：直接登录、CAS、OAuth2
 */

/**
 * 获取验证码
 */
export function getCaptcha() {
  return request({
    url: '/captchaImage',
    method: 'get',
    headers: { isToken: false }
  })
}

/**
 * CAS登录入口（前端应用调用）
 *
 * 后端决定跳转到哪个 SSO 登录页。
 *
 * 流程：
 * 1. 无 ticket → 后端返回 redirect（SSO登录页地址），前端跳转
 * 2. 有 ticket → 后端验证 ticket → 返回 token，前端存储并跳转目标页面
 *
 * @param {Object} params - 参数
 * @param {String} params.ticket - ST票据（从SSO登录页回调带回）
 * @param {String} params.service - 服务URL（前端应用的回调地址）
 * @param {String} params.redirectUri - 登录成功后跳转的目标页面
 * @param {String} params.clientId - 客户端ID（如 sso-admin-web）
 */
export function casLogin(params) {
  return request({
    url: '/sso/cas/login',
    method: 'get',
    params: {
      ticket: params.ticket,
      service: params.service,
      redirect_uri: params.redirectUri,
      clientId: params.clientId || import.meta.env.VITE_APP_CLIENT_ID
    },
    headers: {
      isToken: false
    }
  })
}

/**
 * 登录状态检查
 * 前端从 localStorage 获取 tgtId，通过参数传递给后端
 * 后端从 Redis 验证 tgtId 是否有效
 *
 * @param {Object} params - 检查参数
 * @param {String} params.service - CAS服务URL（业务应用的回调地址）
 * @param {String} params.oauthClientId - OAuth2客户端ID
 * @param {String} params.redirectUri - 重定向URI
 * @param {String} params.scope - 授权范围
 * @param {String} params.state - 状态参数
 * @param {String} params.tgtId - TGT ID（从localStorage获取）
 */
export function checkLoginStatus(params) {
  return request({
    url: '/sso/check',
    method: 'get',
    params: {
      service: params.service,
      oauth_client_id: params.oauthClientId,
      redirect_uri: params.redirectUri,
      scope: params.scope,
      state: params.state,
      tgt_id: params.tgtId
    },
    headers: {
      isToken: false,
    }
  })
}

/**
 * 统一登录
 * @param {Object} data - 登录数据
 *
 * 通用参数（继承 PasswordLoginBody）：
 * - username: 用户名
 * - password: 密码
 * - clientId: Sa-Token客户端（如 pc）
 * - grantType: 授权类型（如 password）
 * - code: 验证码
 * - uuid: 验证码UUID
 *
 * CAS模式额外参数：
 * - service: 服务URL
 *
 * OAuth2模式额外参数：
 * - oauthClientId: OAuth2客户端ID
 * - redirectUri: 重定向URI
 * - scope: 授权范围
 * - state: 状态参数
 */
export function ssoLogin(data) {
  return request({
    url: '/sso/login',
    method: 'post',
    data,
    headers: { 
      isToken: false,
      isEncrypt: true,
      repeatSubmit: false  
    }
  })
}

/**
 * 退出登录
 * @param {Object} params - 退出参数
 * @param {String} params.tgtId - TGT ID（从localStorage获取）
 * @param {String} params.service - 登出后跳转地址
 */
export function ssoLogout(params) {
  return request({
    url: '/sso/logout',
    method: 'post',
    params: {
      tgt_id: params?.tgtId,
      service: params?.service
    }
  })
}

/**
 * OAuth2授权确认
 * @param {Object} data - 授权数据
 * @param {String} data.oauthClientId - OAuth2客户端ID
 * @param {String} data.redirectUri - 重定向URI
 * @param {String} data.scope - 授权范围
 * @param {String} data.state - 状态参数
 * @param {Boolean} data.approved - 是否同意授权
 */
export function ssoConsent(data) {
  return request({
    url: '/sso/consent',
    method: 'post',
    data: {
      oauthClientId: data.oauthClientId,
      redirectUri: data.redirectUri,
      scope: data.scope,
      state: data.state,
      approved: data.approved
    }
  })
}

// 获取登录历史（用户中心）
export function getLoginHistory(params) {
  return request({
    url: '/sso/authLog/my',
    method: 'get',
    params
  })
}

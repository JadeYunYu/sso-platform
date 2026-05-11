import Cookies from 'js-cookie'

const TokenKey = 'Sso-Token'
const TgtKey = 'Sso-TGT'  // Cookie key for TGT（与后端 @CookieValue 一致）

// Token管理（Cookie）
// Token用于API认证，每个应用有自己的Token
export function getToken() {
  return Cookies.get(TokenKey)
}

export function setToken(token) {
  return Cookies.set(TokenKey, token)
}

export function removeToken() {
  return Cookies.remove(TokenKey)
}

// TGT管理（Cookie）
// TGT用于SSO登录状态检测，OAuth2授权端点通过Cookie检测登录状态
// Cookie名称必须与后端 @CookieValue("Sso-TGT") 一致
export function getTgt() {
  return Cookies.get(TgtKey)
}

export function setTgt(tgt) {
  // 设置 Cookie，同源策略下可被后端读取
  // 设置 path=/ 确保所有路径都能携带此 Cookie
  return Cookies.set(TgtKey, tgt, { path: '/' })
}

export function removeTgt() {
  return Cookies.remove(TgtKey, { path: '/' })
}

// 清除所有SSO相关凭证
export function clearSsoCredentials() {
  removeToken()
  removeTgt()
}
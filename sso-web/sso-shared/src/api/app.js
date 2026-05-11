import request from '../utils/request'

/**
 * 应用相关API（用户端）
 */

// 获取已授权应用列表（用户端"我的应用"）
export function getAuthorizedApps() {
  return request({
    url: '/sso/app/authorized',
    method: 'get'
  })
}
import request from 'sso-shared/utils/request'

// 获取Dashboard统计数据
export function getDashboardStats() {
  return request({
    url: '/sso/dashboard/stats',
    method: 'get'
  })
}

// 获取登录趋势
export function getLoginTrend(days = 7) {
  return request({
    url: '/sso/dashboard/loginTrend',
    method: 'get',
    params: { days }
  })
}

// 获取应用登录排行
export function getAppLoginRank(period = 'today', limit = 5) {
  return request({
    url: '/sso/dashboard/appRank',
    method: 'get',
    params: { period, limit }
  })
}

// 获取最近认证日志
export function getRecentAuthLogs(limit = 10) {
  return request({
    url: '/sso/dashboard/recentAuthLogs',
    method: 'get',
    params: { limit }
  })
}
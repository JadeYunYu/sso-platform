import request from 'sso-shared/utils/request'

// 查询认证日志列表
export function listAuthLog(query) {
  return request({
    url: '/sso/authLog/list',
    method: 'get',
    params: query
  })
}

// 查询认证日志详情
export function getAuthLog(id) {
  return request({
    url: '/sso/authLog/' + id,
    method: 'get'
  })
}

// 统计认证日志
export function statisticsAuthLog(query) {
  return request({
    url: '/sso/authLog/statistics',
    method: 'get',
    params: query
  })
}
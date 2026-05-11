import request from 'sso-shared/utils/request'

// 查询推送日志列表
export function listWebhookLog(query) {
  return request({
    url: '/sso/webhookLog/list',
    method: 'get',
    params: query
  })
}

// 查询推送日志详情
export function getWebhookLog(id) {
  return request({
    url: '/sso/webhookLog/' + id,
    method: 'get'
  })
}

// 删除推送日志
export function delWebhookLog(ids) {
  return request({
    url: '/sso/webhookLog/' + ids,
    method: 'delete'
  })
}

// 清空推送日志
export function clearWebhookLog() {
  return request({
    url: '/sso/webhookLog/clear',
    method: 'delete'
  })
}
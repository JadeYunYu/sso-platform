import request from '../utils/request'

/**
 * 站内消息 API
 */

// 获取未读消息数量
export function getUnreadCount() {
  return request({
    url: '/system/siteMessage/unreadCount',
    method: 'get'
  })
}

// 获取最近消息列表
export function getRecentMessages(limit = 5) {
  return request({
    url: '/system/siteMessage/recent',
    method: 'get',
    params: { limit }
  })
}

// 分页查询消息列表
export function listSiteMessage(query) {
  return request({
    url: '/system/siteMessage/list',
    method: 'get',
    params: query
  })
}

// 获取消息详情
export function getSiteMessage(messageId) {
  return request({
    url: '/system/siteMessage/' + messageId,
    method: 'get'
  })
}

// 标记单条消息已读
export function markAsRead(messageId) {
  return request({
    url: '/system/siteMessage/read/' + messageId,
    method: 'put'
  })
}

// 标记全部已读
export function markAllAsRead() {
  return request({
    url: '/system/siteMessage/readAll',
    method: 'put'
  })
}

// 删除消息
export function delSiteMessage(messageIds) {
  return request({
    url: '/system/siteMessage/' + messageIds,
    method: 'delete'
  })
}
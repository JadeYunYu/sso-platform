import request from '../utils/request'

/**
 * 通知公告 API
 */

// 查询公告列表（管理端）
export function listNotice(query) {
  return request({
    url: '/system/notice/list',
    method: 'get',
    params: query
  })
}

// 查询公告详细
export function getNotice(noticeId) {
  return request({
    url: '/system/notice/' + noticeId,
    method: 'get'
  })
}

// 新增公告
export function addNotice(data) {
  return request({
    url: '/system/notice',
    method: 'post',
    data: data
  })
}

// 修改公告
export function updateNotice(data) {
  return request({
    url: '/system/notice',
    method: 'put',
    data: data
  })
}

// 删除公告
export function delNotice(noticeId) {
  return request({
    url: '/system/notice/' + noticeId,
    method: 'delete'
  })
}

// 发布公告
export function publishNotice(noticeId) {
  return request({
    url: '/system/notice/publish/' + noticeId,
    method: 'put'
  })
}

// 撤回公告
export function revokeNotice(noticeId) {
  return request({
    url: '/system/notice/revoke/' + noticeId,
    method: 'put'
  })
}

// 置顶/取消置顶
export function toggleTop(noticeId) {
  return request({
    url: '/system/notice/toggleTop/' + noticeId,
    method: 'put'
  })
}

// 用户端查看公告（增加阅读量并标记已读）
export function viewNotice(noticeId) {
  return request({
    url: '/system/notice/view/' + noticeId,
    method: 'get'
  })
}

// 获取当前用户可见的公告列表（我的公告）
export function listMyNotice(query) {
  return request({
    url: '/system/notice/myList',
    method: 'get',
    params: query
  })
}

// 批量标记公告为已读
export function markNoticeReadBatch(noticeIds) {
  return request({
    url: '/system/notice/batch/read',
    method: 'post',
    data: noticeIds
  })
}

// 标记所有公告为已读
export function markAllNoticeRead() {
  return request({
    url: '/system/notice/markAll',
    method: 'post'
  })
}

// 获取未读公告数量
export function getNoticeUnreadCount() {
  return request({
    url: '/system/notice/unreadCount',
    method: 'get'
  })
}
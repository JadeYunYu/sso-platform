import request from 'sso-shared/utils/request'

// 查询应用列表
export function listApp(query) {
  return request({
    url: '/sso/app/list',
    method: 'get',
    params: query
  })
}

// 查询所有应用列表（不分页）
export function listAllApp(query) {
  return request({
    url: '/sso/app/listAll',
    method: 'get',
    params: query
  })
}

// 查询应用详情
export function getApp(id) {
  return request({
    url: '/sso/app/' + id,
    method: 'get'
  })
}

// 注册应用
export function addApp(data) {
  return request({
    url: '/sso/app',
    method: 'post',
    data: data
  })
}

// 更新应用
export function updateApp(data) {
  return request({
    url: '/sso/app',
    method: 'put',
    data: data
  })
}

// 删除应用
export function delApp(id) {
  return request({
    url: '/sso/app/' + id,
    method: 'delete'
  })
}

// 重置密钥
export function resetAppSecret(id) {
  return request({
    url: '/sso/app/resetSecret/' + id,
    method: 'put'
  })
}
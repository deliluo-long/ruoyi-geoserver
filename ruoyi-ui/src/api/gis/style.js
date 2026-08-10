import request from '@/utils/request'

export function listStyle(query) {
  return request({
    url: '/gis/style/list',
    method: 'get',
    params: query
  })
}

export function getStyleSld(name) {
  return request({
    url: '/gis/style/sld/' + name,
    method: 'get'
  })
}

export function addStyle(data) {
  return request({
    url: '/gis/style',
    method: 'post',
    data: data
  })
}

export function updateStyle(name, data) {
  return request({
    url: '/gis/style/' + name,
    method: 'put',
    data: data
  })
}

export function delStyle(name) {
  return request({
    url: '/gis/style/' + name,
    method: 'delete'
  })
}

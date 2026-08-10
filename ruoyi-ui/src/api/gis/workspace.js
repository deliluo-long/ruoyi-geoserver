import request from '@/utils/request'

export function listWorkspace(query) {
  return request({
    url: '/gis/workspace/list',
    method: 'get',
    params: query
  })
}

export function addWorkspace(data) {
  return request({
    url: '/gis/workspace',
    method: 'post',
    data: data
  })
}

export function delWorkspace(name) {
  return request({
    url: '/gis/workspace/' + name,
    method: 'delete'
  })
}

export function existsWorkspace(name) {
  return request({
    url: '/gis/workspace/exists/' + name,
    method: 'get'
  })
}

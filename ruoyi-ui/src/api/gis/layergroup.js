import request from '@/utils/request'

export function listLayerGroup(workspace) {
  return request({
    url: '/gis/layergroup/list/' + workspace,
    method: 'get'
  })
}

export function getLayerGroup(workspace, name) {
  return request({
    url: '/gis/layergroup/' + workspace + '/' + name,
    method: 'get'
  })
}

export function addLayerGroup(workspace, data) {
  return request({
    url: '/gis/layergroup/' + workspace,
    method: 'post',
    params: { name: data.name, title: data.title, bounds: data.bounds },
    data: data.layerNames
  })
}

export function delLayerGroup(workspace, name) {
  return request({
    url: '/gis/layergroup/' + workspace + '/' + name,
    method: 'delete'
  })
}

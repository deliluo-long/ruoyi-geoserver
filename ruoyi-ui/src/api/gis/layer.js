import request from '@/utils/request'

export function listLayer(query) {
  return request({
    url: '/gis/layer/list',
    method: 'get',
    params: query
  })
}

export function getLayer(workspace, name) {
  return request({
    url: '/gis/layer/' + workspace + '/' + name,
    method: 'get'
  })
}

export function getLayerBounds(workspace, name) {
  return request({
    url: '/gis/layer/bounds/' + workspace + '/' + name,
    method: 'get'
  })
}

export function delLayer(workspace, name) {
  return request({
    url: '/gis/layer/' + workspace + '/' + name,
    method: 'delete'
  })
}

export function getPreviewUrl(workspace, name, bbox, width, height) {
  return request({
    url: '/gis/layer/preview/' + workspace + '/' + name,
    method: 'get',
    params: { bbox, width, height }
  })
}

export function getWfsUrl(workspace, name) {
  return request({
    url: '/gis/layer/wfs/' + workspace + '/' + name,
    method: 'get'
  })
}

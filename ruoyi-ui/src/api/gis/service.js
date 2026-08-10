import request from '@/utils/request'

export function getServiceStatus() {
  return request({
    url: '/gis/service/status',
    method: 'get'
  })
}

export function getWmsUrl(workspace, layer, bbox, width, height) {
  return request({
    url: '/gis/service/wms/' + workspace + '/' + layer,
    method: 'get',
    params: { bbox, width, height }
  })
}

export function getWfsUrl(workspace, layer, outputFormat) {
  return request({
    url: '/gis/service/wfs/' + workspace + '/' + layer,
    method: 'get',
    params: { outputFormat }
  })
}

export function getCapabilities(service) {
  return request({
    url: '/gis/service/capabilities/' + service,
    method: 'get'
  })
}

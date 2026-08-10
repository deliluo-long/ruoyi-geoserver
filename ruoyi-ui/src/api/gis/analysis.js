import request from '@/utils/request'

export function listAnalysis(query) {
  return request({
    url: '/gis/analysis/list',
    method: 'get',
    params: query
  })
}

export function getAnalysis(id) {
  return request({
    url: '/gis/analysis/' + id,
    method: 'get'
  })
}

export function addAnalysis(data) {
  return request({
    url: '/gis/analysis',
    method: 'post',
    data: data
  })
}

export function executeAnalysis(id) {
  return request({
    url: '/gis/analysis/execute/' + id,
    method: 'post'
  })
}

export function delAnalysis(id) {
  return request({
    url: '/gis/analysis/' + id,
    method: 'delete'
  })
}

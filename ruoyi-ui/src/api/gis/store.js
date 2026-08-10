import request from '@/utils/request'

export function listDataStores(workspace) {
  return request({
    url: '/gis/store/datastores/' + workspace,
    method: 'get'
  })
}

export function listCoverageStores(workspace) {
  return request({
    url: '/gis/store/coveragestores/' + workspace,
    method: 'get'
  })
}

export function listAllStores(workspace) {
  return request({
    url: '/gis/store/all/' + workspace,
    method: 'get'
  })
}

export function getDataStoreDetail(workspace, name) {
  return request({
    url: '/gis/store/datastore/' + workspace + '/' + name,
    method: 'get'
  })
}

export function createShapefileStore(workspace, storeName, shapefilePath) {
  return request({
    url: '/gis/store/shapefile/' + workspace + '/' + storeName,
    method: 'post',
    data: shapefilePath
  })
}

export function createPostGISStore(workspace, storeName, data) {
  return request({
    url: '/gis/store/postgis/' + workspace + '/' + storeName,
    method: 'post',
    data: data
  })
}

export function delDataStore(workspace, name) {
  return request({
    url: '/gis/store/datastore/' + workspace + '/' + name,
    method: 'delete'
  })
}

export function delCoverageStore(workspace, name) {
  return request({
    url: '/gis/store/coveragestore/' + workspace + '/' + name,
    method: 'delete'
  })
}

export function createGeoTiffStore(workspace, storeName, geoTiffPath) {
  return request({
    url: '/gis/store/geotiff/' + workspace + '/' + storeName,
    method: 'post',
    data: geoTiffPath
  })
}

export function createImageMosaicStore(workspace, storeName, mosaicDir) {
  return request({
    url: '/gis/store/imagemosaic/' + workspace + '/' + storeName,
    method: 'post',
    data: mosaicDir
  })
}

export function publishCoverage(workspace, storeName, coverageName, title, srs) {
  return request({
    url: '/gis/store/coverage/' + workspace + '/' + storeName + '/' + coverageName,
    method: 'post',
    params: { title, srs }
  })
}

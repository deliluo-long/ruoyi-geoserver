<template>
  <div class="app-container map-viewer">
    <el-row :gutter="10" class="toolbar">
      <el-col :span="20">
        <el-button-group>
          <el-button size="small" icon="el-icon-plus" @click="zoomIn">放大</el-button>
          <el-button size="small" icon="el-icon-minus" @click="zoomOut">缩小</el-button>
          <el-button size="small" icon="el-icon-refresh" @click="resetView">重置</el-button>
          <el-button size="small" icon="el-icon-rank" @click="toggleFullscreen">全屏</el-button>
          <el-button size="small" icon="el-icon-aim" @click="fitToAllLayers">定位图层</el-button>
        </el-button-group>
        <el-select v-model="selectedWorkspace" placeholder="选择工作空间" size="small" style="margin-left: 10px; width: 150px;" @change="loadLayers">
          <el-option
            v-for="ws in workspaceList"
            :key="ws.name"
            :label="ws.name"
            :value="ws.name"
          >
            <i class="el-icon-folder-opened" style="color: #409EFF; margin-right: 5px;"></i>
            {{ ws.name }}
          </el-option>
        </el-select>
        <el-button size="small" type="primary" icon="el-icon-check" @click="loadSelectedLayers" style="margin-left: 10px;">加载选中图层</el-button>
      </el-col>
    </el-row>
    <el-row :gutter="10" class="map-row">
      <el-col :span="4" class="layer-panel">
        <el-card class="box-card">
          <div slot="header" class="clearfix">
            <span><i class="el-icon-layers" style="color: #409EFF; margin-right: 5px;"></i>图层列表</span>
          </div>
          <el-tree
            ref="layerTree"
            :data="layerTree"
            show-checkbox
            node-key="id"
            @check="onLayerChange"
          >
            <span class="custom-tree-node" slot-scope="{ node, data }">
              <span>
                <i class="el-icon-map" style="color: #67C23A; margin-right: 5px;"></i>
                {{ node.label }}
              </span>
            </span>
          </el-tree>
        </el-card>
      </el-col>
      <el-col :span="20" class="map-col">
        <div ref="mapContainer" class="map-container" id="mapContainer"></div>
      </el-col>
    </el-row>
  </div>
</template>

<script>
import 'ol/ol.css'
import Map from 'ol/Map'
import View from 'ol/View'
import TileLayer from 'ol/layer/Tile'
import XYZ from 'ol/source/XYZ'
import TileWMS from 'ol/source/TileWMS'
import { defaults as defaultControls, ScaleLine } from 'ol/control'
import { transformExtent } from 'ol/proj'
import { listWorkspace } from "@/api/gis/workspace"
import { listLayer, getLayerBounds } from "@/api/gis/layer"

export default {
  name: "Viewer",
  data() {
    return {
      map: null,
      workspaceList: [],
      layerTree: [],
      selectedWorkspace: undefined,
      selectedLayers: [],
      wmsLayers: [],
      // 中国中心位置（EPSG:3857），约东经104°、北纬35°
      initialCenter: [11560000, 4200000],
      initialZoom: 4,
      geoServerUrl: process.env.VUE_APP_GEOSERVER_URL || 'http://localhost:8081/geoserver'
    }
  },
  mounted() {
    this.$nextTick(() => {
      this.initMap()
      this.loadWorkspaces()
    })
    // 监听窗口大小变化，更新地图尺寸
    this.__resizeHandler = () => {
      if (this.map) {
        this.map.updateSize()
      }
    }
    window.addEventListener('resize', this.__resizeHandler)
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.__resizeHandler)
  },
  activated() {
    this.$nextTick(() => {
      if (this.map) {
        this.map.updateSize()
      }
    })
  },
  methods: {
    initMap() {
      try {
        const container = this.$refs.mapContainer
        if (!container) {
          console.error('Map container not found')
          return
        }

        this.map = new Map({
          target: container,
          layers: [
            new TileLayer({
              source: new XYZ({
                url: 'http://webrd0{1-4}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&x={x}&y={y}&z={z}',
                crossOrigin: null,
                tileLoadFunction: function(tile, src) {
                  const img = tile.getImage();
                  img.src = src;
                }
              }),
              name: 'base',
              visible: true
            })
          ],
          view: new View({
            center: this.initialCenter,
            zoom: this.initialZoom
          }),
          controls: defaultControls().extend([
            new ScaleLine()
          ])
        })

        // 延迟更新尺寸，确保容器布局完成
        this.$nextTick(() => {
          if (this.map) {
            this.map.updateSize()
          }
        })
        setTimeout(() => {
          if (this.map) {
            this.map.updateSize()
          }
        }, 200)

        console.log('Map initialized successfully')
      } catch (error) {
        console.error('Failed to initialize map:', error)
        this.$modal.msgError('地图初始化失败: ' + error.message)
      }
    },
    
    loadWorkspaces() {
      listWorkspace().then(response => {
        this.workspaceList = response.rows || []
        if (this.workspaceList.length > 0) {
          this.selectedWorkspace = this.workspaceList[0].name
          this.loadLayers()
        }
      }).catch(error => {
        console.error('Failed to load workspaces:', error)
        this.$modal.msgError('加载工作空间失败')
      })
    },
    
    loadLayers() {
      if (!this.selectedWorkspace) return
      
      listLayer({ workspace: this.selectedWorkspace }).then(response => {
        const layers = response.rows || []
        this.layerTree = layers.map(layer => ({
          id: layer.name,
          label: layer.title || layer.name,
          name: layer.name,
          workspace: layer.workspaceName || this.selectedWorkspace
        }))
      }).catch(error => {
        console.error('Failed to load layers:', error)
        this.$modal.msgError('加载图层列表失败')
      })
    },
    
    onLayerChange(checkedNodes, checkedKeys) {
      const checkedIds = checkedKeys.checkedKeys || []
      this.selectedLayers = checkedIds
      this.syncWmsLayers(checkedIds)
    },

    // 增量同步WMS图层：勾选的添加，取消的移除
    syncWmsLayers(checkedIds) {
      if (!this.map) return

      // 1. 移除已被取消勾选的图层
      const removed = this.wmsLayers.filter(layer => !checkedIds.includes(layer.get('name')))
      removed.forEach(layer => {
        this.map.removeLayer(layer)
      })
      this.wmsLayers = this.wmsLayers.filter(layer => checkedIds.includes(layer.get('name')))

      // 2. 添加新勾选的图层
      const existingNames = this.wmsLayers.map(layer => layer.get('name'))
      const toAdd = checkedIds.filter(name => !existingNames.includes(name))
      toAdd.forEach(layerName => {
        try {
          const wmsLayer = new TileLayer({
            source: new TileWMS({
              url: this.geoServerUrl + '/wms',
              params: {
                'LAYERS': this.selectedWorkspace + ':' + layerName,
                'TILED': true,
                'FORMAT': 'image/png',
                'TRANSPARENT': true
              },
              serverType: 'geoserver',
              crossOrigin: 'anonymous'
            }),
            name: layerName
          })
          this.map.addLayer(wmsLayer)
          this.wmsLayers.push(wmsLayer)
        } catch (error) {
          console.error('Failed to add layer:', layerName, error)
        }
      })

      // 强制地图重新渲染，确保新增图层正确显示
      this.map.render()

      // 新增图层时自动定位
      if (toAdd.length > 0) {
        this.fitToAllLayers()
      }
    },

    loadSelectedLayers() {
      if (this.selectedLayers.length === 0) {
        this.$modal.msgWarning("请先选择要加载的图层")
        return
      }

      if (!this.map) {
        this.$modal.msgError("地图未初始化")
        return
      }

      this.syncWmsLayers(this.selectedLayers)
      this.$modal.msgSuccess("已加载 " + this.selectedLayers.length + " 个图层")
    },

    clearWmsLayers() {
      if (this.wmsLayers) {
        this.wmsLayers.forEach(layer => {
          if (this.map) {
            this.map.removeLayer(layer)
          }
        })
        this.wmsLayers = []
      }
    },
    
    fitToAllLayers() {
      if (this.selectedLayers.length === 0) {
        this.$modal.msgWarning("请先加载图层")
        return
      }
      
      const promises = this.selectedLayers.map(layerName => 
        getLayerBounds(this.selectedWorkspace, layerName)
      )
      
      Promise.all(promises).then(results => {
        let minx = Infinity, miny = Infinity, maxx = -Infinity, maxy = -Infinity
        
        results.forEach(response => {
          if (response.data && response.data.minx !== undefined) {
            minx = Math.min(minx, response.data.minx)
            miny = Math.min(miny, response.data.miny)
            maxx = Math.max(maxx, response.data.maxx)
            maxy = Math.max(maxy, response.data.maxy)
          }
        })
        
        if (minx !== Infinity && this.map) {
          const extent = [minx, miny, maxx, maxy]
          const transformedExtent = transformExtent(extent, 'EPSG:4326', 'EPSG:3857')
          this.map.getView().fit(transformedExtent, {
            size: this.map.getSize(),
            padding: [50, 50, 50, 50]
          })
        }
      }).catch(error => {
        console.error('Failed to get layer bounds:', error)
        this.$modal.msgWarning("无法获取图层边界")
      })
    },
    
    zoomIn() {
      if (this.map) {
        const view = this.map.getView()
        view.setZoom(view.getZoom() + 1)
      }
    },
    
    zoomOut() {
      if (this.map) {
        const view = this.map.getView()
        view.setZoom(view.getZoom() - 1)
      }
    },
    
    resetView() {
      if (!this.map) return
      if (this.wmsLayers.length > 0) {
        // 已加载图层时，重置到所有图层的范围
        this.fitToAllLayers()
      } else {
        // 无图层时，恢复到初始视图
        const view = this.map.getView()
        view.setCenter(this.initialCenter)
        view.setZoom(this.initialZoom)
      }
    },
    
    toggleFullscreen() {
      const mapContainer = this.$refs.mapContainer
      if (mapContainer.requestFullscreen) {
        mapContainer.requestFullscreen()
      } else if (mapContainer.webkitRequestFullscreen) {
        mapContainer.webkitRequestFullscreen()
      }
    }
  }
}
</script>

<style scoped>
.map-viewer {
  padding: 10px;
  height: calc(100vh - 84px);
  display: flex;
  flex-direction: column;
}
.toolbar {
  margin-bottom: 10px;
  flex-shrink: 0;
}
.map-row {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
}
.map-col {
  height: 100%;
  position: relative;
}
.layer-panel {
  height: 100%;
  overflow-y: auto;
}
.layer-panel .box-card {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.layer-panel .box-card >>> .el-card__body {
  flex: 1;
  overflow-y: auto;
}
.map-container {
  width: 100%;
  height: 100%;
  min-height: 500px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #ffffff;
  position: absolute;
  top: 0;
  left: 0;
}
.custom-tree-node {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  padding-right: 8px;
}
</style>

<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" :inline="true" v-show="showSearch">
      <el-form-item label="工作空间" prop="workspace">
        <el-select v-model="queryParams.workspace" placeholder="请选择工作空间" clearable size="small" @change="handleQuery">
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
      </el-form-item>
      <el-form-item label="图层名称" prop="name">
        <el-input
          v-model="queryParams.name"
          placeholder="请输入图层名称"
          clearable
          size="small"
          prefix-icon="el-icon-search"
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-map-location"
          size="mini"
          @click="handleOpenViewer"
        >地图浏览</el-button>
      </el-col>
      <right-toolbar @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="layerList" border stripe>
      <el-table-column label="序号" type="index" width="60" align="center">
        <template slot-scope="scope">
          <i class="el-icon-map" style="color: #67C23A; margin-right: 5px;"></i>
          {{ scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="工作空间" prop="workspaceName" width="150">
        <template slot-scope="scope">
          <el-tag type="info" effect="plain">
            <i class="el-icon-folder" style="margin-right: 3px;"></i>
            {{ scope.row.workspaceName || queryParams.workspace }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="图层名称" prop="name">
        <template slot-scope="scope">
          <el-link type="primary" icon="el-icon-picture" @click="handleDetail(scope.row)">
            <span style="margin-left: 5px;">{{ scope.row.name }}</span>
          </el-link>
        </template>
      </el-table-column>
      <el-table-column label="标题" prop="title" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <i class="el-icon-document" style="color: #E6A23C; margin-right: 5px;"></i>
          {{ scope.row.title || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="坐标系统" prop="srs" width="120">
        <template slot-scope="scope">
          <el-tag size="small" v-if="scope.row.srs">
            <i class="el-icon-location" style="margin-right: 3px;"></i>
            {{ scope.row.srs }}
          </el-tag>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="边界范围" prop="bounds" width="280" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <span v-if="scope.row.bounds" style="font-size: 12px; color: #909399;">
            <i class="el-icon-aim" style="margin-right: 3px;"></i>{{ scope.row.bounds }}
          </span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" prop="enabled" width="80">
        <template slot-scope="scope">
          <el-tag :type="scope.row.enabled ? 'success' : 'danger'" size="small">
            <i :class="scope.row.enabled ? 'el-icon-check' : 'el-icon-close'" style="margin-right: 3px;"></i>
            {{ scope.row.enabled ? '启用' : '禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="280">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-zoom-in"
            @click="handlePreview(scope.row)"
            style="color: #409EFF;"
          >预览</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-info"
            @click="handleDetail(scope.row)"
            style="color: #909399;"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-cpu"
            @click="handleAiAnalyze(scope.row)"
            style="color: #7F77DD;"
          >AI 分析</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-download"
            @click="handleExport(scope.row)"
            style="color: #E6A23C;"
          >导出</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['gis:layer:remove']"
            style="color: #F56C6C;"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 图层详情对话框 -->
    <el-dialog title="图层详情" :visible.sync="detailOpen" width="800px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="图层名称">
          <el-tag type="primary">{{ detailData.name }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="工作空间">
          <el-tag type="info">{{ detailData.workspaceName || queryParams.workspace }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="标题">{{ detailData.title || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="detailData.enabled ? 'success' : 'danger'">
            {{ detailData.enabled ? '启用' : '禁用' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="坐标系统">
          <el-tag size="small" v-if="detailData.srs">{{ detailData.srs }}</el-tag>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="类型">{{ detailData.type || '-' }}</el-descriptions-item>
        <el-descriptions-item label="边界范围" :span="2">
          <span v-if="detailData.bounds">{{ detailData.bounds }}</span>
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ detailData.description || '-' }}</el-descriptions-item>
      </el-descriptions>
      
      <el-divider content-position="left">服务地址</el-divider>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="WMS服务">
          <el-link type="primary" @click="copyUrl(wmsServiceUrl)">
            <i class="el-icon-link"></i> {{ wmsServiceUrl }}
          </el-link>
        </el-descriptions-item>
        <el-descriptions-item label="WFS服务">
          <el-link type="primary" @click="copyUrl(wfsServiceUrl)">
            <i class="el-icon-link"></i> {{ wfsServiceUrl }}
          </el-link>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 图层预览对话框 -->
    <el-dialog :title="previewTitle" :visible.sync="previewOpen" width="90%" top="2vh" append-to-body @opened="initPreviewMap">
      <div class="preview-container">
        <div class="preview-info">
          <el-descriptions :column="4" border size="small">
            <el-descriptions-item label="图层名称">
              <el-tag type="primary">{{ previewLayer.name }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="工作空间">
              <el-tag type="info">{{ previewLayer.workspaceName || queryParams.workspace }}</el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="坐标系统">
              <el-tag size="small" v-if="previewLayer.srs">{{ previewLayer.srs }}</el-tag>
              <span v-else>-</span>
            </el-descriptions-item>
            <el-descriptions-item label="边界范围">
              <span v-if="previewLayer.bounds">{{ previewLayer.bounds }}</span>
              <span v-else>-</span>
            </el-descriptions-item>
          </el-descriptions>
        </div>
        <div class="preview-toolbar">
          <el-button-group>
            <el-button size="mini" icon="el-icon-plus" @click="previewZoomIn">放大</el-button>
            <el-button size="mini" icon="el-icon-minus" @click="previewZoomOut">缩小</el-button>
            <el-button size="mini" icon="el-icon-refresh" @click="previewReset">重置</el-button>
            <el-button size="mini" icon="el-icon-aim" @click="fitToLayer">定位到图层</el-button>
          </el-button-group>
        </div>
        <div ref="previewMapContainer" class="preview-map"></div>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import 'ol/ol.css'
import Map from 'ol/Map'
import View from 'ol/View'
import TileLayer from 'ol/layer/Tile'
import ImageLayer from 'ol/layer/Image'
import XYZ from 'ol/source/XYZ'
import ImageWMS from 'ol/source/ImageWMS'
import { defaults as defaultControls, ScaleLine } from 'ol/control'
import { transformExtent } from 'ol/proj'
import { listLayer, delLayer, getLayerBounds } from "@/api/gis/layer"
import { listWorkspace } from "@/api/gis/workspace"

export default {
  name: "Layer",
  data() {
    return {
      loading: true,
      showSearch: true,
      total: 0,
      layerList: [],
      workspaceList: [],
      previewOpen: false,
      previewTitle: "图层预览",
      previewLayer: {},
      previewMap: null,
      wmsUrl: "",
      layerBounds: null,
      detailOpen: false,
      detailData: {},
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        workspace: undefined,
        name: undefined
      }
    }
  },
  computed: {
    geoServerUrl() {
      return process.env.VUE_APP_GEOSERVER_URL || 'http://localhost:8081/geoserver'
    },
    wmsServiceUrl() {
      if (!this.detailData.name) return ''
      const workspace = this.detailData.workspaceName || this.queryParams.workspace
      return this.geoServerUrl + '/wms?layers=' + workspace + ':' + this.detailData.name
    },
    wfsServiceUrl() {
      if (!this.detailData.name) return ''
      const workspace = this.detailData.workspaceName || this.queryParams.workspace
      return this.geoServerUrl + '/wfs?service=WFS&version=1.0.0&request=GetFeature&typeName=' + workspace + ':' + this.detailData.name
    }
  },
  created() {
    this.getWorkspaceList()
  },
  methods: {
    getWorkspaceList() {
      listWorkspace().then(response => {
        this.workspaceList = response.rows || []
        const workspaceFromQuery = this.$route.query.workspace
        if (workspaceFromQuery) {
          this.queryParams.workspace = workspaceFromQuery
        } else if (this.workspaceList.length > 0) {
          this.queryParams.workspace = this.workspaceList[0].name
        }
        this.getList()
      })
    },
    getList() {
      if (!this.queryParams.workspace) {
        this.$modal.msgWarning("请先选择工作空间")
        return
      }
      this.loading = true
      listLayer(this.queryParams).then(response => {
        this.layerList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    handleOpenViewer() {
      this.$router.push({ path: '/gis/viewer' })
    },
    handleDetail(row) {
      const workspace = row.workspaceName || this.queryParams.workspace
      getLayerBounds(workspace, row.name).then(response => {
        this.detailData = { ...row }
        if (response.data && response.data.minx !== undefined) {
          this.detailData.bounds = `${response.data.minx.toFixed(4)}, ${response.data.miny.toFixed(4)}, ${response.data.maxx.toFixed(4)}, ${response.data.maxy.toFixed(4)}`
        }
        this.detailOpen = true
      }).catch(() => {
        this.detailData = row
        this.detailOpen = true
      })
    },
    handlePreview(row) {
      this.previewLayer = row
      const workspace = row.workspaceName || this.queryParams.workspace
      this.wmsUrl = this.geoServerUrl + '/wms?service=WMS&version=1.1.0&request=GetMap&layers=' + workspace + ':' + row.name + '&width=1024&height=768&srs=EPSG:3857&format=image/png&transparent=true'
      this.previewTitle = '图层预览 - ' + (row.title || row.name)
      this.previewOpen = true
    },
    // 场景化 AI 入口：唤起全局 AI 抽屉并预置图层诊断问题
    handleAiAnalyze(row) {
      const workspace = row.workspaceName || this.queryParams.workspace
      const title = row.title || row.name
      const question = `请深度分析图层 ${workspace}:${row.name}（${title}）：` +
        `说明它的类型、坐标系、边界范围和属性字段结构，` +
        `评估它适合做哪些空间分析（如缓冲区、相交、区域统计），并给出可视化配色建议。` +
        `如果有预览地址请一并提供。`
      if (this.$aiAssistant) {
        this.$aiAssistant.open(question)
      } else {
        this.$message.warning('AI 助手组件未加载')
      }
    },
    initPreviewMap() {
      if (this.previewMap) {
        this.previewMap.setTarget(null)
        this.previewMap = null
      }
      
      const workspace = this.previewLayer.workspaceName || this.queryParams.workspace
      const layerName = this.previewLayer.name
      
      const wmsSource = new ImageWMS({
        url: this.geoServerUrl + '/wms',
        params: {
          'LAYERS': workspace + ':' + layerName,
          'TILED': true,
          'FORMAT': 'image/png',
          'TRANSPARENT': true
        },
        serverType: 'geoserver',
        crossOrigin: 'anonymous'
      })
      
      this.previewMap = new Map({
        target: this.$refs.previewMapContainer,
        layers: [
          // 底图：使用高德地图（国内访问稳定），配合 tileLoadFunction 规避系统代理干扰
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
          }),
          new ImageLayer({
            source: wmsSource
          })
        ],
        view: new View({
          center: [0, 0],
          zoom: 1
        }),
        controls: defaultControls().extend([
          new ScaleLine()
        ])
      })

      this.fitToLayer()
    },
    fitToLayer() {
      const workspace = this.previewLayer.workspaceName || this.queryParams.workspace
      const layerName = this.previewLayer.name
      
      getLayerBounds(workspace, layerName).then(response => {
        if (response.data && response.data.minx !== undefined) {
          const bounds = response.data
          const extent = [bounds.minx, bounds.miny, bounds.maxx, bounds.maxy]
          
          const transformedExtent = transformExtent(extent, 'EPSG:4326', 'EPSG:3857')
          
          this.previewMap.getView().fit(transformedExtent, {
            size: this.previewMap.getSize(),
            padding: [50, 50, 50, 50]
          })
        }
      }).catch(() => {
        this.$modal.msgWarning("无法获取图层边界，请手动调整视图")
      })
    },
    previewZoomIn() {
      if (this.previewMap) {
        const view = this.previewMap.getView()
        view.setZoom(view.getZoom() + 1)
      }
    },
    previewZoomOut() {
      if (this.previewMap) {
        const view = this.previewMap.getView()
        view.setZoom(view.getZoom() - 1)
      }
    },
    previewReset() {
      this.fitToLayer()
    },
    copyUrl(url) {
      navigator.clipboard.writeText(url).then(() => {
        this.$modal.msgSuccess("URL 已复制到剪贴板")
      }).catch(() => {
        this.$modal.msgError("复制失败")
      })
    },
    handleExport(row) {
      const workspace = row.workspaceName || this.queryParams.workspace
      const wfsUrl = this.geoServerUrl + '/wfs?service=WFS&version=1.0.0&request=GetFeature&typeName=' + workspace + ':' + row.name + '&outputFormat=SHAPE-ZIP'
      window.open(wfsUrl, '_blank')
    },
    handleDelete(row) {
      const workspace = row.workspaceName || this.queryParams.workspace
      this.$modal.confirm('是否确认删除图层"' + row.name + '"？删除后不可恢复！').then(function() {
        return delLayer(workspace, row.name)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    }
  }
}
</script>

<style scoped>
.preview-container {
  height: 600px;
}
.preview-info {
  margin-bottom: 10px;
}
.preview-toolbar {
  margin-bottom: 10px;
}
.preview-map {
  width: 100%;
  height: calc(100% - 100px);
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background: #ffffff;
}</style>

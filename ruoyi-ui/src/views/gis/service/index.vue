<template>
  <div class="app-container">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card class="box-card">
          <div slot="header" class="clearfix">
            <span>GeoServer 服务状态</span>
          </div>
          <div class="status-info">
            <p><strong>连接状态：</strong>
              <el-tag :type="connected ? 'success' : 'danger'">
                {{ connected ? '已连接' : '未连接' }}
              </el-tag>
            </p>
            <p><strong>服务地址：</strong>{{ geoserverUrl }}</p>
          </div>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card class="box-card">
          <div slot="header" class="clearfix">
            <span>服务能力文档</span>
          </div>
          <div class="capabilities-info">
            <p><strong>WMS Capabilities：</strong>
              <el-link :href="wmsCapabilities" target="_blank" type="primary">{{ wmsCapabilities }}</el-link>
            </p>
            <p><strong>WFS Capabilities：</strong>
              <el-link :href="wfsCapabilities" target="_blank" type="primary">{{ wfsCapabilities }}</el-link>
            </p>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="box-card" style="margin-top: 20px;">
      <div slot="header" class="clearfix">
        <span>图层服务地址生成</span>
      </div>
      <el-form :model="serviceForm" label-width="100px">
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="工作空间">
              <el-select v-model="serviceForm.workspace" placeholder="请选择工作空间" @change="handleWorkspaceChange">
                <el-option
                  v-for="ws in workspaceList"
                  :key="ws.name"
                  :label="ws.name"
                  :value="ws.name"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="图层">
              <el-select v-model="serviceForm.layer" placeholder="请选择图层">
                <el-option
                  v-for="layer in layerList"
                  :key="layer.name"
                  :label="layer.name"
                  :value="layer.name"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item>
              <el-button type="primary" @click="generateServiceUrl">生成服务地址</el-button>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div v-if="generatedUrl" class="generated-url">
        <p><strong>WMS服务地址：</strong></p>
        <el-input v-model="generatedWmsUrl" readonly>
          <el-button slot="append" @click="copyToClipboard(generatedWmsUrl)">复制</el-button>
        </el-input>
        <p style="margin-top: 15px;"><strong>WFS服务地址：</strong></p>
        <el-input v-model="generatedWfsUrl" readonly>
          <el-button slot="append" @click="copyToClipboard(generatedWfsUrl)">复制</el-button>
        </el-input>
      </div>
    </el-card>
  </div>
</template>

<script>
import { getServiceStatus, getWmsUrl, getWfsUrl } from "@/api/gis/service";
import { listWorkspace } from "@/api/gis/workspace";
import { listLayer } from "@/api/gis/layer";

export default {
  name: "Service",
  data() {
    return {
      connected: false,
      geoserverUrl: "",
      wmsCapabilities: "",
      wfsCapabilities: "",
      workspaceList: [],
      layerList: [],
      serviceForm: {
        workspace: undefined,
        layer: undefined
      },
      generatedUrl: false,
      generatedWmsUrl: "",
      generatedWfsUrl: ""
    };
  },
  created() {
    this.getStatus();
    this.getWorkspaceList();
  },
  methods: {
    getStatus() {
      getServiceStatus().then(response => {
        // connected 和 geoserverUrl 在响应顶层（AjaxResult.put）
        this.connected = response.connected;
        this.geoserverUrl = response.geoserverUrl;
        // 基于geoserverUrl构建capabilities链接
        this.wmsCapabilities = this.geoserverUrl + "/wms?service=WMS&version=1.1.0&request=GetCapabilities";
        this.wfsCapabilities = this.geoserverUrl + "/wfs?service=WFS&version=1.0.0&request=GetCapabilities";
      });
    },
    getWorkspaceList() {
      listWorkspace().then(response => {
        this.workspaceList = response.rows || [];
      });
    },
    handleWorkspaceChange(workspace) {
      listLayer({ workspace: workspace }).then(response => {
        this.layerList = response.rows || [];
      });
    },
    generateServiceUrl() {
      if (!this.serviceForm.workspace || !this.serviceForm.layer) {
        this.$modal.msgWarning("请选择工作空间和图层");
        return;
      }
      this.generatedWmsUrl = this.geoserverUrl + "/wms?service=WMS&version=1.1.0&request=GetMap&layers=" + this.serviceForm.workspace + ":" + this.serviceForm.layer + "&width=768&height=384&srs=EPSG:4326&format=image/png";
      this.generatedWfsUrl = this.geoserverUrl + "/wfs?service=WFS&version=1.0.0&request=GetFeature&typeName=" + this.serviceForm.workspace + ":" + this.serviceForm.layer + "&outputFormat=application/json";
      this.generatedUrl = true;
    },
    copyToClipboard(text) {
      navigator.clipboard.writeText(text).then(() => {
        this.$modal.msgSuccess("已复制到剪贴板");
      });
    }
  }
};
</script>

<style scoped>
.status-info p, .capabilities-info p {
  margin: 10px 0;
}
.generated-url {
  margin-top: 20px;
  padding: 15px;
  background: #f5f7fa;
  border-radius: 4px;
}
</style>

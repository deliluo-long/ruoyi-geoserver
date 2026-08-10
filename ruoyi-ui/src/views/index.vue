<template>
  <div class="app-container home">
    <!-- 欢迎横幅 -->
    <el-card class="welcome-card" shadow="hover">
      <div class="welcome-content">
        <div class="welcome-left">
          <i class="el-icon-map-location welcome-icon"></i>
          <div class="welcome-text">
            <h2>欢迎使用 RuoYi-GISServer 地理信息系统平台</h2>
            <p>基于 GeoServer + Spring Boot + Vue + OpenLayers 构建的一站式 GIS 管理平台</p>
          </div>
        </div>
        <div class="welcome-right">
          <el-tag type="success" effect="dark">GeoServer 2.22.0</el-tag>
          <el-tag type="primary" effect="dark">OpenLayers 6.x</el-tag>
        </div>
      </div>
    </el-card>

    <!-- 功能模块卡片 -->
    <el-row :gutter="20" class="module-row">
      <el-col :xs="24" :sm="12" :md="6" v-for="(item, index) in modules" :key="index">
        <el-card class="module-card" shadow="hover" @click.native="goToModule(item.path)">
          <div class="module-icon" :style="{ background: item.color }">
            <i :class="item.icon"></i>
          </div>
          <div class="module-info">
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-divider />

    <!-- 技术架构 -->
    <el-row :gutter="20">
      <el-col :sm="24" :lg="12">
        <el-card class="tech-card" shadow="hover">
          <div slot="header" class="clearfix">
            <span><i class="el-icon-s-platform"></i> 技术架构</span>
          </div>
          <el-row :gutter="20">
            <el-col :span="12">
              <h4>后端技术</h4>
              <ul class="tech-list">
                <li>Spring Boot 2.5.15</li>
                <li>Spring Security</li>
                <li>MyBatis</li>
                <li>GeoServer REST API</li>
                <li>GeoTools 28.0</li>
                <li>MySQL 8.0</li>
                <li>Redis</li>
              </ul>
            </el-col>
            <el-col :span="12">
              <h4>前端技术</h4>
              <ul class="tech-list">
                <li>Vue 2.x</li>
                <li>Element UI</li>
                <li>OpenLayers 6.x</li>
                <li>Axios</li>
                <li>Vuex</li>
                <li>Vue Router</li>
              </ul>
            </el-col>
          </el-row>
        </el-card>
      </el-col>

      <el-col :sm="24" :lg="12">
        <el-card class="tech-card" shadow="hover">
          <div slot="header" class="clearfix">
            <span><i class="el-icon-s-grid"></i> GIS 核心功能</span>
          </div>
          <ul class="feature-list">
            <li>
              <i class="el-icon-folder-opened"></i>
              <div>
                <strong>工作空间管理</strong>
                <span>创建、删除、查询 GeoServer 工作空间</span>
              </div>
            </li>
            <li>
              <i class="el-icon-files"></i>
              <div>
                <strong>数据存储管理</strong>
                <span>支持 Shapefile、PostGIS、GeoTIFF、ImageMosaic</span>
              </div>
            </li>
            <li>
              <i class="el-icon-picture"></i>
              <div>
                <strong>图层管理</strong>
                <span>图层发布、预览、批量操作、WMS/WFS 服务</span>
              </div>
            </li>
            <li>
              <i class="el-icon-brush"></i>
              <div>
                <strong>样式管理</strong>
                <span>SLD 样式创建、编辑、删除</span>
              </div>
            </li>
            <li>
              <i class="el-icon-share"></i>
              <div>
                <strong>图层组管理</strong>
                <span>图层组的创建、查询、删除</span>
              </div>
            </li>
            <li>
              <i class="el-icon-aim"></i>
              <div>
                <strong>空间分析</strong>
                <span>缓冲区分析、相交、并集、差异、区域统计</span>
              </div>
            </li>
            <li>
              <i class="el-icon-map"></i>
              <div>
                <strong>地图浏览</strong>
                <span>OpenLayers 地图浏览、图层切换、全屏</span>
              </div>
            </li>
            <li>
              <i class="el-icon-connection"></i>
              <div>
                <strong>服务管理</strong>
                <span>WMS/WFS/WCS Capabilities、服务状态监控</span>
              </div>
            </li>
          </ul>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
export default {
  name: "Index",
  data() {
    return {
      modules: [
        {
          title: "工作空间",
          desc: "管理 GeoServer 工作空间",
          icon: "el-icon-folder-opened",
          color: "#1565c0",
          path: "/gis/workspace"
        },
        {
          title: "图层管理",
          desc: "发布和管理地图图层",
          icon: "el-icon-picture",
          color: "#2e7d32",
          path: "/gis/layer"
        },
        {
          title: "地图浏览",
          desc: "在线浏览地图服务",
          icon: "el-icon-map",
          color: "#e65100",
          path: "/gis/viewer"
        },
        {
          title: "空间分析",
          desc: "GIS 空间分析工具",
          icon: "el-icon-aim",
          color: "#6a1b9a",
          path: "/gis/analysis"
        }
      ]
    }
  },
  methods: {
    goToModule(path) {
      this.$router.push(path).catch(() => {})
    }
  }
}
</script>

<style scoped lang="scss">
.home {
  padding: 20px;
}

/* 欢迎卡片 */
.welcome-card {
  margin-bottom: 20px;
  background: linear-gradient(135deg, #0d47a1 0%, #1565c0 50%, #1976d2 100%);
  border: none;

  ::v-deep .el-card__body {
    padding: 24px 30px;
  }
}

.welcome-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.welcome-left {
  display: flex;
  align-items: center;

  .welcome-icon {
    font-size: 56px;
    color: #90caf9;
    margin-right: 20px;
  }
}

.welcome-text {
  h2 {
    color: #fff;
    font-size: 22px;
    margin: 0 0 8px 0;
    font-weight: 600;
  }
  p {
    color: rgba(255,255,255,0.75);
    font-size: 14px;
    margin: 0;
  }
}

.welcome-right {
  display: flex;
  gap: 10px;
}

/* 功能模块卡片 */
.module-row {
  margin-bottom: 20px;
}

.module-card {
  cursor: pointer;
  transition: all 0.3s;
  margin-bottom: 10px;

  ::v-deep .el-card__body {
    display: flex;
    align-items: center;
    padding: 20px;
  }

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 8px 24px rgba(0,0,0,0.12);
  }
}

.module-icon {
  width: 56px;
  height: 56px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
  flex-shrink: 0;

  i {
    font-size: 28px;
    color: #fff;
  }
}

.module-info {
  h3 {
    font-size: 16px;
    margin: 0 0 4px 0;
    color: #303133;
  }
  p {
    font-size: 13px;
    color: #909399;
    margin: 0;
  }
}

/* 技术架构卡片 */
.tech-card {
  margin-bottom: 20px;

  .clearfix span {
    font-size: 16px;
    font-weight: 600;
    color: #303133;

    i {
      margin-right: 8px;
      color: #1565c0;
    }
  }
}

.tech-list {
  list-style: none;
  padding: 0;
  margin: 0;

  li {
    padding: 8px 0;
    border-bottom: 1px solid #f0f0f0;
    color: #606266;
    font-size: 14px;

    &:last-child {
      border-bottom: none;
    }

    &::before {
      content: "▪";
      color: #1565c0;
      margin-right: 8px;
    }
  }

  h4 {
    color: #303133;
    margin-bottom: 12px;
    font-size: 15px;
  }
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 0;

  li {
    display: flex;
    align-items: flex-start;
    padding: 10px 0;
    border-bottom: 1px solid #f0f0f0;

    &:last-child {
      border-bottom: none;
    }

    i {
      font-size: 20px;
      color: #1565c0;
      margin-right: 12px;
      margin-top: 2px;
    }

    div {
      flex: 1;

      strong {
        display: block;
        font-size: 14px;
        color: #303133;
        margin-bottom: 2px;
      }

      span {
        font-size: 13px;
        color: #909399;
      }
    }
  }
}
</style>

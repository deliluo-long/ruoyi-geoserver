<template>
  <div class="app-container home">
    <!-- 欢迎横幅：终末地控制台头部 -->
    <el-card class="welcome-card" shadow="never">
      <div class="welcome-content">
        <div class="welcome-left">
          <div class="welcome-text">
            <span class="ef-eyebrow">// HOME / 概览</span>
            <h2>欢迎使用 RuoYi-GISServer 地理信息系统平台</h2>
            <p>基于 GeoServer + Spring Boot + Vue + OpenLayers 构建的一站式 GIS 管理平台</p>
          </div>
        </div>
        <div class="welcome-right">
          <span class="ver-tag">GeoServer 2.22.0</span>
          <span class="ver-tag">OpenLayers 6.x</span>
        </div>
      </div>
    </el-card>

    <!-- 功能模块：记录行卡片（切角 + 编号） -->
    <el-row :gutter="20" class="module-row">
      <el-col :xs="24" :sm="12" :md="6" v-for="(item, index) in modules" :key="index">
        <el-card class="module-card" shadow="never" @click.native="goToModule(item.path)">
          <div class="module-no">{{ String(index + 1).padStart(2, '0') }}</div>
          <div class="module-info">
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
          <i class="el-icon-arrow-right module-arrow"></i>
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
          path: "/gis/workspace"
        },
        {
          title: "图层管理",
          desc: "发布和管理地图图层",
          path: "/gis/layer"
        },
        {
          title: "地图浏览",
          desc: "在线浏览地图服务",
          path: "/gis/viewer"
        },
        {
          title: "空间分析",
          desc: "GIS 空间分析工具",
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

/* 眉标（宽体英文小字） */
.ef-eyebrow {
  font-family: 'Saira', sans-serif;
  font-stretch: 125%;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.14em;
  text-transform: uppercase;
  color: #5c5c5c;
  display: block;
  margin-bottom: 6px;
}

/* 欢迎卡片：白板 + 顶边粗墨页签（套件全局已给 el-card），本体不再加蓝渐变 */
.welcome-card {
  margin-bottom: 20px;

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
}

.welcome-text {
  h2 {
    color: var(--ef-ink, #161616);
    font-size: 22px;
    margin: 0 0 8px 0;
    font-weight: 700;
  }
  p {
    color: #5c5c5c;
    font-size: 14px;
    margin: 0;
  }
}

/* 版本号：编号标签语言（墨底白字，宽体等宽数字） */
.welcome-right {
  display: flex;
  gap: 10px;

  .ver-tag {
    font-family: 'Saira', sans-serif;
    font-stretch: 112%;
    font-variant-numeric: tabular-nums;
    background: #161616;
    color: #fff;
    font-size: 13px;
    font-weight: 600;
    padding: 0.15em 1.2em 0.15em 0.6em;
    -webkit-mask: linear-gradient(-45deg, transparent calc(7px - 1px), #000 7px);
    mask: linear-gradient(-45deg, transparent calc(7px - 1px), #000 7px);
  }
}

/* 功能模块卡片：记录行语言，切角 + 空心大编号 + 悬停黄擦入 */
.module-row {
  margin-bottom: 20px;
}

.module-card {
  cursor: pointer;
  position: relative;
  isolation: isolate;
  overflow: hidden;
  margin-bottom: 10px;
  transition: background 0.2s cubic-bezier(0.2, 0.7, 0.1, 1);

  ::v-deep .el-card__body {
    display: flex;
    align-items: center;
    padding: 20px;
  }

  &::before {
    content: "";
    position: absolute;
    inset: 0;
    background: var(--ef-signal, #fffa00);
    transform: scaleX(0);
    transform-origin: left;
    transition: transform 0.28s cubic-bezier(0.7, 0, 0.2, 1);
    z-index: -1;
  }

  &:hover::before { transform: scaleX(1); }
  &:hover .module-arrow { transform: translateX(4px); }
}

.module-no {
  font-family: 'Saira', sans-serif;
  font-stretch: 125%;
  font-variant-numeric: tabular-nums;
  font-weight: 800;
  font-size: 2.2rem;
  line-height: 1;
  color: transparent;
  -webkit-text-stroke: 2px #161616;
  margin-right: 18px;
  flex-shrink: 0;
  transition: color 0.2s ease;
}
.module-card:hover .module-no {
  color: #161616;
}

.module-info {
  flex: 1;
  h3 {
    font-size: 16px;
    margin: 0 0 4px 0;
    color: #161616;
    font-weight: 700;
  }
  p {
    font-size: 13px;
    color: #5c5c5c;
    margin: 0;
  }
}

.module-arrow {
  color: #5c5c5c;
  transition: transform 0.2s cubic-bezier(0.16, 1, 0.3, 1);
}

/* 技术架构卡片：细线化 */
.tech-card {
  margin-bottom: 20px;

  .clearfix span {
    font-size: 16px;
    font-weight: 700;
    color: #161616;

    i {
      margin-right: 8px;
      color: #161616;
    }
  }
}

.tech-list {
  list-style: none;
  padding: 0;
  margin: 0;

  li {
    padding: 8px 0;
    border-bottom: 1px solid #d9d9d6;
    color: #5c5c5c;
    font-size: 14px;

    &:last-child {
      border-bottom: none;
    }

    &::before {
      content: "";
      display: inline-block;
      width: 8px;
      height: 3px;
      background: #161616;
      margin-right: 8px;
      vertical-align: middle;
    }
  }

  h4 {
    color: #161616;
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
    border-bottom: 1px solid #d9d9d6;

    &:last-child {
      border-bottom: none;
    }

    i {
      font-size: 20px;
      color: #161616;
      margin-right: 12px;
      margin-top: 2px;
    }

    div {
      flex: 1;

      strong {
        display: block;
        font-size: 14px;
        color: #161616;
        margin-bottom: 2px;
      }

      span {
        font-size: 13px;
        color: #5c5c5c;
      }
    }
  }
}
</style>

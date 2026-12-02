# RuoYi-GeoServer 地理信息服务平台

GeoServer 与 RuoYi-Vue 深度集成的综合性地理信息服务平台，内置 AI 智能助手（Agent + Function Calling）驱动 GIS 空间分析。

## 功能特性

### 平台管理
- **工作空间管理**: 创建、删除、查询 GeoServer 工作空间
- **数据存储管理**: 管理矢量数据存储和栅格数据存储
- **图层管理**: 发布、预览、删除地图图层
- **样式管理**: 创建和管理 SLD 样式文件
- **地图服务**: 生成 WMS/WFS 服务地址
- **地图浏览**: 在线地图浏览和图层控制

### 空间分析（WPS）
- **缓冲区分析**（`gs:BufferFeatureCollection`）: 按距离生成缓冲面，米/度自动换算，结果自动落图层
- **相交分析**（`gs:IntersectionFeatureCollection`）: 两图层重叠部分，属性合并
- **联合分析**（`gs:UnionFeatureCollection`）: 两图层要素合并
- **差异分析**（JTS 本地计算）: layer1 减去与 layer2 重叠部分
- **区域统计**（`gs:RasterZonalStatistics`）: 按矢量分区统计栅格（count/min/max/sum/avg）
- 分析结果自动发布为新图层，可直接在图层管理页预览

### AI 智能助手（ruoyi-ai 模块）
基于 OpenAI 兼容协议（默认智谱 glm-4-flash，可切换 DeepSeek 等）的 ReAct Agent，把 GIS 能力注册为 Function Calling 工具：

| 工具 | 功能 | 说明 |
|---|---|---|
| `list_layers` | 图层列表查询 | 名称/类型/坐标系/边界 |
| `list_workspaces` | 工作空间查询 | |
| `describe_layer` | 图层深度诊断 | 元数据+字段结构+预览地址，供"AI 分析"场景按钮 |
| `buffer_analysis` | 缓冲区分析 | 结果自动落图层 |
| `intersection_analysis` | 相交分析 | 第一图层须为线/面 |
| `union_analysis` | 联合分析 | 两图层几何类型须一致 |
| `difference_analysis` | 差异分析 | 建议均为面要素 |
| `zonal_statistics` | 栅格区域统计 | 分区须为面要素 |
| `get_layer_preview_url` | WMS 预览地址 | 无效边界自动回退 |

支持同步对话（`POST /ai/chat/sync`）与 SSE 流式对话（`GET /ai/chat/stream`），前端 `AiAssistant` 组件可嵌入任意业务页面。

## 技术栈

### 后端
- Spring Boot 2.5.15
- MyBatis
- GeoServer 2.22.0（REST + WPS，支持 Docker 部署）
- JTS 1.19（本地几何计算）

### 前端
- Vue 2.x
- Element UI
- OpenLayers 6.x

### 数据库
- MySQL 8.0
- Redis

## 项目结构

```
ruoyi-geoserver/
├── ruoyi-admin/           # 后端主模块
├── ruoyi-common/          # 公共模块
├── ruoyi-framework/       # 框架模块
├── ruoyi-system/          # 系统模块
├── ruoyi-gis/             # GIS 核心模块（GeoServer REST/WPS 客户端）
├── ruoyi-ai/              # AI Agent 模块（LLM + GIS 工具注册）
├── ruoyi-quartz/          # 定时任务模块
├── ruoyi-generator/       # 代码生成模块
├── ruoyi-ui/              # 前端项目
└── sql/                   # 数据库脚本
```

## 快速开始

### 前置条件

1. JDK 1.8+
2. Maven 3.6+
3. Node.js 14+
4. MySQL 8.0+
5. Redis
6. GeoServer 2.22.0（本地或 Docker，如 `kartoza/geoserver:2.22.0`，含 WPS 扩展）

### 安装步骤

1. **创建数据库**
```sql
CREATE DATABASE ry_vue DEFAULT CHARACTER SET utf8mb4;
USE ry_vue;
-- 执行 sql/ 下的初始化脚本
```

2. **配置数据库与 GeoServer 连接**
编辑 `ruoyi-admin/src/main/resources/application.yml` 与 `application-druid.yml`

```yaml
geoserver:
  url: http://localhost:8081/geoserver       # GeoServer REST/WPS 地址
  internal-url: http://localhost:8080/geoserver  # Docker 部署时容器内地址（WPS Reference 用）
  username: admin
  password: geoserver

ai:
  assistant:
    enabled: true
    base-url: https://open.bigmodel.cn/api/paas/v4
    api-key: ${AI_ASSISTANT_APIKEY:<YOUR_API_KEY>}   # 真实密钥勿提交
    model: glm-4-flash
```

3. **编译后端**
```bash
cd ruoyi-geoserver
mvn clean install -DskipTests
```

4. **安装前端依赖**
```bash
cd ruoyi-ui
npm install
```

5. **启动服务**
```bash
# 方式1: 使用启动脚本
start-all.bat

# 方式2: 分别启动
# 启动 GeoServer (端口 8081)
cd geoserver-2.22.0/src/web/app
mvn jetty:run -Djetty.port=8081
# 或 Docker: docker run -d -p 8081:8080 kartoza/geoserver:2.22.0

# 启动后端 (端口 8080)
cd ruoyi-geoserver
mvn spring-boot:run -pl ruoyi-admin

# 启动前端 (端口 80)
cd ruoyi-ui
npm run dev
```

### 访问地址

- 前端: http://localhost:80
- 后端: http://localhost:8080
- GeoServer: http://localhost:8081/geoserver

### 默认账号

- RuoYi: admin / admin123
- GeoServer: admin / geoserver

## Docker 部署 GeoServer 注意事项

GeoServer 运行在 Docker 中时（如 `kartoza/geoserver:2.22.0`，宿主机 8081 → 容器 8080）：

1. **WPS 区域统计的栅格输入**需要 GeoServer 容器内回访自身 WCS 服务，配置 `geoserver.internal-url` 为容器内可达地址（默认 `http://localhost:8080/geoserver`，即容器内自身端口）
2. **分析结果发布目录**：Properties 数据存储指向容器内 `/opt/geoserver/data_dir/data/analysis`，需确保该目录存在且可写

## 常见问题

### 图层边界显示 0.0,0.0,-1.0,-1.0
历史版本发布分析结果图层时未写入边界。现已修复：发布时自动从分析结果 GeoJSON 计算真实 bbox 并写入 featureType 配置。存量问题图层可重新执行分析覆盖发布。

### WPS 叠加分析报"无法获取要素数据"
检查图层是否为矢量图层且已启用（WFS `GetFeature` 能返回数据）。

### Union 报"Different default geometries"
`gs:UnionFeatureCollection` 要求两图层默认几何类型一致（如都是面）。

### 区域统计无结果
栅格图层须为 RASTER 类型；分区图层必须是面要素（点/线无法做分区），且与栅格范围有空间交集。

## 相关文档

- [需求说明文档](../GeoServer-RuoYi集成平台需求说明文档.md)
- [开发提示词](../ruoyi-geoserver开发提示词.md)

## 许可证

MIT License

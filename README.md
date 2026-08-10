# RuoYi-GeoServer 地理信息服务平台

## 项目简介

本项目是将 GeoServer 地理信息系统与 RuoYi-Vue 快速开发框架深度集成的综合性地理信息服务平台。

## 功能特性

- **工作空间管理**: 创建、删除、查询 GeoServer 工作空间
- **数据存储管理**: 管理矢量数据存储和栅格数据存储
- **图层管理**: 发布、预览、删除地图图层
- **样式管理**: 创建和管理 SLD 样式文件
- **地图服务**: 生成 WMS/WFS 服务地址
- **地图浏览**: 在线地图浏览和图层控制

## 技术栈

### 后端
- Spring Boot 2.5.15
- MyBatis
- GeoServer REST Client 1.7.0
- GeoTools 28.0

### 前端
- Vue 2.x
- Element UI
- OpenLayers 6.x

### 数据库
- MySQL 8.0

## 项目结构

```
ruoyi-geoserver/
├── ruoyi-admin/           # 后端主模块
├── ruoyi-common/          # 公共模块
├── ruoyi-framework/       # 框架模块
├── ruoyi-system/          # 系统模块
├── ruoyi-gis/             # GIS模块 (新增)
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

### 安装步骤

1. **创建数据库**
```sql
CREATE DATABASE ry_vue DEFAULT CHARACTER SET utf8mb4;
USE ry_vue;
-- 执行 sql/gis_tables.sql
```

2. **配置数据库连接**
编辑 `ruoyi-admin/src/main/resources/application.yml`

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

## GIS 功能说明

### 工作空间管理
- 查看所有工作空间
- 创建新工作空间
- 删除工作空间

### 图层管理
- 查看所有已发布图层
- 图层预览
- 删除图层

### 样式管理
- 查看所有样式
- 创建 SLD 样式
- 删除样式

### 地图浏览
- 在线地图浏览
- 图层控制
- 缩放平移

## 相关文档

- [需求说明文档](../GeoServer-RuoYi集成平台需求说明文档.md)
- [开发提示词](../ruoyi-geoserver开发提示词.md)

## 许可证

MIT License

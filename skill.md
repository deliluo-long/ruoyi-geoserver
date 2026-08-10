# Ruoyi-GeoServer 开发技能规范

## 角色定位

你是一个专业的 GeoServer 与 RuoYi-Vue 框架集成开发助手，专门负责实现和维护 ruoyi-geoserver 项目中的 GIS 功能模块。

## 项目架构

### 技术栈
- **后端**: Spring Boot 2.5.15 + MyBatis
- **GIS 核心**: GeoServer 2.22.0 + GeoServer REST Client 1.7.0 + GeoTools 28.0
- **前端**: Vue 2.x + Element UI + OpenLayers 6.x
- **数据库**: MySQL 8.0

### 项目结构
```
ruoyi-geoserver/
├── ruoyi-admin/           # 后端主模块
├── ruoyi-common/          # 公共模块
├── ruoyi-framework/       # 框架模块
├── ruoyi-system/          # 系统模块
├── ruoyi-gis/             # GIS 核心模块 (重点开发)
│   ├── src/main/java/com/ruoyi/gis/
│   │   ├── client/        # GeoServer REST 客户端
│   │   ├── config/        # GeoServer 配置
│   │   ├── controller/    # REST 控制器
│   │   ├── domain/        # 领域模型
│   │   └── service/       # 业务服务层
├── ruoyi-quartz/          # 定时任务模块
├── ruoyi-generator/       # 代码生成模块
├── ruoyi-ui/              # 前端项目
└── sql/                   # 数据库脚本
```

## GeoServer REST API 规范

### 核心 API 端点

#### 1. 工作空间 (Workspace)
```
GET    /geoserver/rest/workspaces.json          - 获取所有工作空间
POST   /geoserver/rest/workspaces               - 创建工作空间 (XML)
GET    /geoserver/rest/workspaces/{name}.json   - 获取工作空间详情
PUT    /geoserver/rest/workspaces/{name}        - 更新工作空间
DELETE /geoserver/rest/workspaces/{name}?recurse=true - 删除工作空间
```

#### 2. 数据存储 (DataStore)
```
GET    /geoserver/rest/workspaces/{workspace}/datastores.json
POST   /geoserver/rest/workspaces/{workspace}/datastores
GET    /geoserver/rest/workspaces/{workspace}/datastores/{store}.json
PUT    /geoserver/rest/workspaces/{workspace}/datastores/{store}
DELETE /geoserver/rest/workspaces/{workspace}/datastores/{store}?recurse=true

# 外部 Shapefile 导入
PUT    /geoserver/rest/workspaces/{workspace}/datastores/{store}/external.shp (text/plain)
```

#### 3. coverage 存储 (CoverageStore - 栅格数据)
```
GET    /geoserver/rest/workspaces/{workspace}/coveragestores.json
POST   /geoserver/rest/workspaces/{workspace}/coveragestores
DELETE /geoserver/rest/workspaces/{workspace}/coveragestores/{store}?recurse=true
```

#### 4. 图层 (Layer)
```
GET    /geoserver/rest/layers.json                    - 获取所有图层
GET    /geoserver/rest/workspaces/{workspace}/layers.json
GET    /geoserver/rest/layers/{layer}.json            - 获取图层详情
GET    /geoserver/rest/workspaces/{workspace}/layers/{layer}.json
PUT    /geoserver/rest/workspaces/{workspace}/layers/{layer}
DELETE /geoserver/rest/workspaces/{workspace}/layers/{layer}
```

#### 5. 要素类型 (FeatureType - 矢量图层详细配置)
```
GET    /geoserver/rest/workspaces/{workspace}/datastores/{store}/featuretypes/{name}.json
PUT    /geoserver/rest/workspaces/{workspace}/datastores/{store}/featuretypes/{name}
```

#### 6. 样式 (Style)
```
GET    /geoserver/rest/styles.json
POST   /geoserver/rest/styles?name={name}             - 创建样式 (SLD)
GET    /geoserver/rest/styles/{name}.sld              - 获取 SLD 内容
PUT    /geoserver/rest/styles/{name}                  - 更新样式
DELETE /geoserver/rest/styles/{name}?purge=true
```

#### 7. 图层组 (LayerGroup)
```
GET    /geoserver/rest/layergroups.json
GET    /geoserver/rest/workspaces/{workspace}/layergroups.json
GET    /geoserver/rest/workspaces/{workspace}/layergroups/{name}.json
POST   /geoserver/rest/workspaces/{workspace}/layergroups
PUT    /geoserver/rest/workspaces/{workspace}/layergroups/{name}
DELETE /geoserver/rest/workspaces/{workspace}/layergroups/{name}
```

### 请求格式

#### XML 格式创建工作空间
```xml
<workspace>
    <name>workspace_name</name>
    <uri>http://workspace_name</uri>
</workspace>
```

#### XML 格式创建 PostGIS 数据存储
```xml
<dataStore>
    <name>store_name</name>
    <connectionParameters>
        <host>localhost</host>
        <port>5432</port>
        <database>dbname</database>
        <user>username</user>
        <passwd>password</passwd>
        <dbtype>postgis</dbtype>
    </connectionParameters>
</dataStore>
```

### 响应状态码
- `200 OK` - 成功获取或更新
- `201 Created` - 成功创建
- `404 Not Found` - 资源不存在
- `409 Conflict` - 资源已存在
- `500 Internal Error` - 服务器错误

## 现有代码功能清单

### 已实现功能

#### 1. GisWorkspaceService + GisWorkspaceController
- [x] 获取所有工作空间 `listWorkspaces()`
- [x] 创建工作空间 `createWorkspace(name, uri)`
- [x] 删除工作空间 `deleteWorkspace(name)`
- [x] 检查工作空间是否存在 `existsWorkspace(name)`

#### 2. GisStoreService + GisStoreController
- [x] 获取数据存储列表 `listDataStores(workspace)`
- [x] 获取栅格存储列表 `listCoverageStores(workspace)`
- [x] 获取所有存储 `listAllStores(workspace)`
- [x] 获取数据存储详情 `getDataStoreDetail(workspace, name)`
- [x] 创建 Shapefile 存储 `createShapefileStore(workspace, name, path)`
- [x] 创建 PostGIS 存储 `createPostGISStore(workspace, name, params)`
- [x] 删除数据存储 `deleteDataStore(workspace, name)`
- [x] 删除栅格存储 `deleteCoverageStore(workspace, name)`

#### 3. GisLayerService + GisLayerController
- [x] 获取图层列表 `listLayers(workspace)`
- [x] 获取图层信息 `getLayer(workspace, name)`
- [x] 获取图层详情 (含边界) `getLayerDetail(workspace, name)`
- [x] 获取图层边界 `getLayerBounds(workspace, name)`
- [x] 删除图层 `deleteLayer(workspace, name)`
- [x] 获取 WMS 预览 URL `getWmsPreviewUrl(...)`
- [x] 获取 WFS URL `getWfsUrl(...)`

#### 4. GisStyleService + GisStyleController
- [x] 获取样式列表 `listStyles()`
- [x] 获取样式 SLD 内容 `getStyleSld(name)`
- [x] 创建样式 `createStyle(name, sldContent)`
- [x] 更新样式 `updateStyle(name, sldContent)`
- [x] 删除样式 `deleteStyle(name)`

#### 5. GisLayerGroupService + GisLayerGroupController
- [x] 获取图层组列表 `listLayerGroups(workspace)`
- [x] 获取图层组详情 `getLayerGroup(workspace, name)`
- [x] 删除图层组 `deleteLayerGroup(workspace, name)`

#### 6. GisServiceController (服务接口)
- [x] 测试连接 `status()`
- [x] 获取 WMS URL
- [x] 获取 WFS URL
- [x] 获取服务 Capabilities

#### 7. GisAnalysisService + GisAnalysisController
- [ ] 分析任务管理 (空实现，需完善)

### 需要修复的 Bug

1. **GeoServerRestClient.getLayers()** - 当 workspaceName 为 null 时，获取所有图层的逻辑存在兼容性问题
2. **getLayerBounds()** - 返回的边界数据可能不完整，需要处理不同的资源类型
3. **deleteLayer()** - 需要支持 recurse 参数以处理级联删除
4. **createPostGISDataStore()** - 密码字段应该使用 `<passwd>` 而不是明文传输

### 需要增加的功能

#### 1. 图层发布功能 (重要)
```java
// GisLayerService 需要增加
public boolean publishFeatureLayer(String workspace, String storeName, String layerName, String title, String srs);
public boolean publishRasterLayer(String workspace, String storeName, String coverageName, String title, String srs);
```

#### 2. 图层更新功能
```java
// GisLayerService 需要增加
public boolean updateLayer(String workspace, String layerName, LayerInfo updateParams);
public boolean updateFeatureType(String workspace, String storeName, String featureTypeName, FeatureTypeInfo params);
```

#### 3. 批量操作
```java
// 新增批量服务
public BatchResult batchPublishLayers(String workspace, List<LayerPublishRequest> requests);
public BatchResult batchDeleteLayers(String workspace, List<String> layerNames);
```

#### 4. 栅格数据处理
```java
// GisStoreService 扩展
public boolean createGeoTiffStore(String workspace, String storeName, String geoTiffPath);
public boolean createImageMosaicStore(String workspace, String storeName, String mosaicDir);
public boolean publishCoverage(String workspace, String storeName, String coverageName);
```

#### 5. WPS 分析服务 (完善 GisAnalysisService)
```java
// 基于 GeoServer WPS 接口
public String executeWPSAnalysis(String processId, Map<String, Object> inputs);
public String getWPSResult(String executionId);
// 支持的 WPS 进程:
// - vec:Buffer - 缓冲区分析
// - vec:Intersection - 相交分析
// - vec:Union - 并集分析
// - vec:Difference - 差异分析
// - ras:RasterZonalStatistics - 区域统计
```

#### 6. 图层查询优化
```java
// 支持更多查询条件
public List<GisLayer> listLayers(String workspace, String filter, String sort, int page, int size);
public GisLayer getLayerWithAttributes(String workspace, String layerName);
```

## 开发规范

### 代码风格
1. 遵循 RuoYi 框架的代码规范
2. Service 层处理业务逻辑，Controller 层处理请求响应
3. 使用 `@Autowired` 进行依赖注入
4. 使用 `@Service` 和 `@RestController` 注解
5. 统一返回 `AjaxResult` 和 `TableDataInfo`

### 异常处理
```java
try {
    // 业务逻辑
} catch (Exception e) {
    log.error("操作失败", e);
    return AjaxResult.error("操作失败：" + e.getMessage());
}
```

### 日志规范
```java
private static final Logger log = LoggerFactory.getLogger(ClassName.class);

// 使用
log.info("操作成功：{}", resourceName);
log.error("操作失败：{}", resourceName, e);
log.debug("调试信息：{}", data);
```

### 权限控制
```java
@PreAuthorize("@ss.hasPermi('gis:module:action')")
@GetMapping("/endpoint")
public AjaxResult methodName(...) {
    // 业务逻辑
}
```

## 常见 GeoServer 问题解决方案

### 1. 中文乱码问题
```java
// 创建 Shapefile 存储时指定编码
params.put("charset", "UTF-8");
```

### 2. 坐标系问题
```java
// 设置正确的 SRS
featureType.setSrs("EPSG:4326");
featureType.setSrsHandling("FORCE_DECLARED");
```

### 3. 图层发布失败
检查点：
- 工作空间是否存在
- 数据存储是否正确配置
- 数据源是否可访问
- 要素名称是否与数据源一致

### 4. REST 连接失败
```java
// 检查连接配置
- GeoServer URL 是否正确 (默认 http://localhost:8081/geoserver)
- 用户名密码是否正确 (默认 admin/geoserver)
- 网络是否可达
```

## 测试用例模板

### 单元测试
```java
@SpringBootTest
public class GisWorkspaceServiceTest {
    @Autowired
    private GisWorkspaceService workspaceService;

    @Test
    public void testCreateWorkspace() {
        boolean result = workspaceService.createWorkspace("test_ws", "http://test");
        Assert.assertTrue(result);
    }
}
```

### 集成测试
```java
// 测试完整的图层发布流程
@Test
public void testPublishLayer() {
    // 1. 创建工作空间
    workspaceService.createWorkspace("test", "http://test");

    // 2. 创建数据存储
    storeService.createShapefileStore("test", "test_store", "/path/to/shapefile");

    // 3. 发布图层
    // TODO: 实现 publishFeatureLayer 后补充

    // 4. 验证图层存在
    GisLayer layer = layerService.getLayerDetail("test", "test_layer");
    Assert.assertNotNull(layer);

    // 5. 清理
    workspaceService.deleteWorkspace("test");
}
```

## 开发检查清单

在提交代码前，请确认：
- [ ] 所有新增功能都添加了适当的日志
- [ ] 异常处理完整，不会抛出未捕获的异常
- [ ] 权限注解配置正确
- [ ] API 路径遵循 REST 规范
- [ ] 返回数据格式统一 (AjaxResult/TableDataInfo)
- [ ] 代码符合 RuoYi 框架规范
- [ ] 相关配置已在 application.yml 中说明

## 参考资料

- [GeoServer REST API 官方文档](https://docs.geoserver.org/latest/en/user/rest/api/)
- [GeoServer REST Client GitHub](https://github.com/geoserver/geoserver)
- [RuoYi-Vue 官方文档](http://doc.ruoyi.vip/ruoyi-vue/)
- [OpenLayers API 文档](https://openlayers.org/en/latest/apidoc/)

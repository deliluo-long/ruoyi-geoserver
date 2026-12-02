# Demo 数据生成脚本说明

本目录脚本用于给 GeoServer 制造演示数据（工作空间 `demo`），覆盖矢量和栅格两种类型。

## 脚本

| 脚本 | 产出 | 内容 |
|---|---|---|
| `make_vector_data.py` | `stations.properties` + `routes.properties` | 8 个监测站点（POINT，扬州瘦西湖周边）+ 4 条巡检路线（LINESTRING），EPSG:4326 |
| `make_raster_data.py` | `visitor_density.tif` | 480×360 游客密度模拟热力图，站点高斯扩散 + 路线走廊叠加，带 ModelTiepoint/ModelPixelScale 地理参考 |

运行（需要 D:\Python313 + numpy/tifffile）：

```bash
env -u PYTHONPATH -u PYTHONHOME "D:/Python313/python.exe" make_vector_data.py
env -u PYTHONPATH -u PYTHONHOME "D:/Python313/python.exe" make_raster_data.py
```

脚本自动写入本地目录并 `docker cp` 进 `geoserver-ai-test` 容器 `/opt/geoserver/data_dir/data/demo/`。

## GeoTools Properties 格式避坑（重要）

**头行是逗号分隔 + 冒号类型声明，数据行是竖线 `|` 分隔**，`=` 只用于分隔 FID 与数据行：

```
_=station_id:String,station_name:String,online_hours:Integer,geom:Geometry:srid=4326
st001=JS-001|五亭桥监测站|online|720|POINT(119.4210 32.4165)
```

曾经踩过的坑（导致 WFS 返回 `geometry:null`、属性粘连成单个字符串）：

- ❌ 用 `=` 做列分隔符 —— Java Properties 语义里 `=` 只在第一个出现处切开 KEY=VALUE，整行被当作一个 String 属性
- ❌ 无类型声明的头行 —— GeoTools 无法推断字段 binding，几何列识别不出
- ❌ Windows CRLF 行尾 —— 必须 `sed -i 's/\r//g'` 洗成 LF（脚本已内置处理）

支持的字段类型：`Integer` / `String` / `Float` / `Geometry`（Geometry 可加 `:srid=4326` 后缀）。

## GeoTIFF 避坑

`tifffile` 的 `extratags` 元组格式是 `(tag_id, dtype, count, value)`：
- dtype=12 是 TIFF DOUBLE
- count 是**元素个数**，不是类型码（曾在此反复报 `pack expected N items`）
- 栅格北上：数据第 0 行对应 lat_max，ModelTiepoint 用 `(0,0,0,LON_MIN,LAT_MAX,0)`

## 发布命令（REST）

```bash
# 矢量（properties data store + featureType，注意 featuretypes 全小写）
curl -u admin:geoserver -X POST -H 'Content-Type: application/json' \
  -d '{"coverageStore":...}'  http://localhost:8081/geoserver/rest/workspaces/demo/datastores
curl -u admin:geoserver -X POST ... /workspaces/demo/datastores/stations_store/featuretypes

# 栅格（GeoTIFF coverage store + coverage）
curl -u admin:geoserver -X POST -H 'Content-Type: application/json' \
  -d '{"coverageStore":{"name":"density_store","type":"GeoTIFF","url":"file:/opt/.../visitor_density.tif"}}' \
  http://localhost:8081/geoserver/rest/workspaces/demo/coveragestores
curl -u admin:geoserver -X POST ... /coveragestores/density_store/coverages
```

删除 featureType 若 403，加 `?recurse=true` 级联删除关联 layer。

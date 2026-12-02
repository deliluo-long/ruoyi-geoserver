package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.client.GeoServerRestClient;
import com.ruoyi.gis.domain.GisAnalysisTask;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GisAnalysisService {

    @Autowired
    private GeoServerRestClient restClient;

    // 内存存储任务
    private final Map<String, GisAnalysisTask> taskStore = new ConcurrentHashMap<>();

    public List<GisAnalysisTask> listTasks() {
        return new ArrayList<>(taskStore.values());
    }

    public GisAnalysisTask getTask(Long id) {
        return taskStore.get(String.valueOf(id));
    }

    public boolean createTask(GisAnalysisTask task) {
        task.setId(java.lang.System.currentTimeMillis());
        task.setStatus("PENDING");
        taskStore.put(String.valueOf(task.getId()), task);
        return true;
    }

    public boolean executeTask(Long id) {
        GisAnalysisTask task = taskStore.get(String.valueOf(id));
        if (task == null) {
            return false;
        }

        task.setStatus("RUNNING");
        String result = executeWPSAnalysis(task.getType(), task.getAnalysisParams());

        if (result != null) {
            task.setStatus("COMPLETED");
            task.setResult(result);
        } else {
            task.setStatus("FAILED");
        }
        return true;
    }

    public boolean deleteTask(Long id) {
        return taskStore.remove(String.valueOf(id)) != null;
    }

    // ==================== WPS 分析功能 ====================

    /**
     * 执行 WPS 分析
     * @param processId WPS 进程 ID，如 vec:Buffer, vec:Intersection 等
     * @param inputs 输入参数 JSON
     * @return 分析结果
     */
    public String executeWPSAnalysis(String processId, String inputs) {
        String inputsXml = buildWPSInputs(inputs);
        return restClient.executeWPSProcess(processId, inputsXml);
    }

    /**
     * 构建 WPS 输入 XML
     */
    private String buildWPSInputs(String jsonInputs) {
        try {
            JSONObject params = JSON.parseObject(jsonInputs);
            StringBuilder sb = new StringBuilder();
            for (String key : params.keySet()) {
                Object value = params.get(key);
                sb.append("<wps:Input>")
                  .append("<ows:Identifier>").append(key).append("</ows:Identifier>")
                  .append("<wps:Data><wps:LiteralData>").append(value).append("</wps:LiteralData></wps:Data>")
                  .append("</wps:Input>");
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 缓冲区分析（gs:BufferFeatureCollection，GeoJSON 输入/输出）
     * WPS 进程按图层坐标系单位计算；EPSG:4326（度）时自动把米换算为度。
     * 分析成功后自动把结果发布为新图层（workspace:routes_buffer_XXm），前端图层列表可见。
     *
     * @param layerName 图层全名 workspace:layername
     * @param distance  缓冲距离（unit 为 meters 时）
     * @param unit      距离单位：meters / degrees
     * @return JSON: { status, result(geojson), publishedLayer, featureCount }
     */
    public String buffer(String layerName, double distance, String unit) {
        if (layerName == null || layerName.isEmpty()) {
            return null;
        }
        double dist = distance;
        boolean isMeters = unit == null || unit.isEmpty() || "meters".equalsIgnoreCase(unit)
                || "meter".equalsIgnoreCase(unit) || "m".equalsIgnoreCase(unit);
        if (isMeters) {
            // 1 度 ≈ 111km（赤道），纬向 1 度 ≈ 111km*cos(lat)。
            // 取图层数据纬度约 32.4°，换算系数 111320*cos(32.4°) ≈ 94000 m/度
            dist = distance / 94000.0;
        }
        String geojson = restClient.executeWPSBuffer(layerName, dist);
        if (geojson == null || geojson.isEmpty()) {
            return null;
        }

        // 自动发布结果图层：{shortName}_buffer_{distance}{unit} （如图层名规范化的 demo:stations_buffer_50m）
        JSONObject result = new JSONObject();
        result.put("status", "success");
        result.put("result", geojson);
        try {
            JSONObject fc = JSON.parseObject(geojson);
            JSONArray feats = fc.getJSONArray("features");
            result.put("featureCount", feats == null ? 0 : feats.size());

            String[] wsName = splitLayerName(layerName);
            String layerShort = wsName[1].replaceAll("[^a-zA-Z0-9_]", "_");
            String distLabel = isMeters ? (long) distance + "m" : distance + "deg";
            String newLayer = layerShort + "_buffer_" + distLabel;
            String published = restClient.publishAnalysisLayer(
                    wsName[0], "analysis_store", newLayer,
                    wsName[1] + " " + (long) distance + (isMeters ? "米" : "度") + "缓冲区",
                    geojson, "EPSG:4326");
            if (published != null) {
                result.put("publishedLayer", published);
                result.put("message", "分析结果已发布为图层 " + published + "，可在图层管理页查看与预览");
            }
        } catch (Exception e) {
            // 发布失败不影响分析结果本身
            result.put("publishError", e.getMessage());
        }
        return result.toJSONString();
    }

    /** workspace:layer -> [workspace, layer]（无前缀时默认 demo） */
    private String[] splitLayerName(String fullName) {
        if (fullName != null && fullName.contains(":")) {
            int idx = fullName.indexOf(':');
            return new String[]{fullName.substring(0, idx), fullName.substring(idx + 1)};
        }
        return new String[]{"demo", fullName == null ? "" : fullName};
    }

    /**
     * 相交分析（gs:IntersectionFeatureCollection）
     * 两图层重叠部分，属性合并。结果自动发布为新图层。
     * 注意：layer1 必须为线或面（进程要求 polygonal/linear）。
     */
    public String intersection(String layer1, String layer2) {
        return runOverlayAnalysis("intersection", layer1, layer2,
                (f1, f2) -> restClient.executeWPSIntersection(layer1, layer2));
    }

    /**
     * 联合分析（gs:UnionFeatureCollection）
     * 合并两图层全部要素。两图层默认几何类型必须一致（如都是面），否则进程报错。
     * 结果自动发布为新图层。
     */
    public String union(String layer1, String layer2) {
        return runOverlayAnalysis("union", layer1, layer2,
                (f1, f2) -> restClient.executeWPSUnion(layer1, layer2));
    }

    /**
     * 差异分析：layer1 中去除与 layer2 重叠后的部分。
     * GeoServer 2.22 WPS 没有 FeatureCollection 级 Difference 进程，
     * 这里用 JTS 在本地逐要素做 geometry.difference 并合并 mask。
     */
    public String difference(String layer1, String layer2) {
        return runOverlayAnalysis("difference", layer1, layer2,
                (f1, f2) -> localDifference(f1, f2));
    }

    /** 叠加分析统一执行 + 结果发布包装 */
    private String runOverlayAnalysis(String kind, String layer1, String layer2,
            java.util.function.BiFunction<String, String, String> executor) {
        if (layer1 == null || layer1.isEmpty() || layer2 == null || layer2.isEmpty()) {
            return null;
        }
        // 输入校验：确保图层存在且能拉到要素
        String f1 = restClient.getFeaturesGeoJson(layer1);
        String f2 = restClient.getFeaturesGeoJson(layer2);
        if (f1 == null) {
            return errorJson("图层不存在或无要素数据: " + layer1);
        }
        if (f2 == null) {
            return errorJson("图层不存在或无要素数据: " + layer2);
        }

        String geojson = executor.apply(f1, f2);
        if (geojson == null || geojson.isEmpty()) {
            return errorJson(kind + " 分析执行失败（请检查两图层几何类型是否兼容，如 Union 要求类型一致、Intersection 第一图层须为线/面）");
        }

        JSONObject result = new JSONObject();
        result.put("status", "success");
        result.put("result", geojson);
        try {
            JSONObject fc = JSON.parseObject(geojson);
            JSONArray feats = fc.getJSONArray("features");
            result.put("featureCount", feats == null ? 0 : feats.size());

            String[] wsName1 = splitLayerName(layer1);
            String layerShort = wsName1[1].replaceAll("[^a-zA-Z0-9_]", "_");
            String newLayer = layerShort + "_" + kind + "_" + System.currentTimeMillis() % 10000;
            String published = restClient.publishAnalysisLayer(
                    wsName1[0], "analysis_store", newLayer,
                    wsName1[1] + " 与 " + splitLayerName(layer2)[1] + " " + kind + " 分析结果",
                    geojson, "EPSG:4326");
            if (published != null) {
                result.put("publishedLayer", published);
                result.put("message", "分析结果已发布为图层 " + published + "，可在图层管理页查看与预览");
            }
        } catch (Exception e) {
            result.put("publishError", e.getMessage());
        }
        return result.toJSONString();
    }

    /**
     * 区域统计分析（gs:RasterZonalStatistics）
     * 栅格输入走 WCS Reference，矢量分区（需为面）走 GeoJSON 内嵌。
     * 返回每个分区的 count/min/max/sum/avg 统计。
     */
    public String zonalStatistics(String rasterLayer, String vectorLayer, String attribute) {
        if (rasterLayer == null || rasterLayer.isEmpty() || vectorLayer == null || vectorLayer.isEmpty()) {
            return errorJson("请提供栅格图层与矢量分区图层全名（workspace:layer）");
        }
        String stats = restClient.executeWPSZonalStatistics(rasterLayer, vectorLayer);
        if (stats == null || stats.isEmpty()) {
            return errorJson("区域统计执行失败：栅格图层必须是栅格(RASTER)类型、分区图层必须为面要素（Point/Line 无法做分区）");
        }
        JSONObject result = new JSONObject();
        result.put("status", "success");
        result.put("rasterLayer", rasterLayer);
        result.put("vectorLayer", vectorLayer);
        result.put("result", stats);
        try {
            JSONObject fc = JSON.parseObject(stats);
            JSONArray feats = fc.getJSONArray("features");
            if (feats == null || feats.isEmpty()) {
                // WPS 正常返回但零分区：几何不兼容（如点/线分区）或栅格分区无交集
                return errorJson("区域统计未产生任何分区结果：分区图层必须是面要素且与栅格范围有空间交集");
            }
            result.put("zoneCount", feats.size());
        } catch (Exception ignore) {
        }
        return result.toJSONString();
    }

    /** error JSON 包装（与成功格式一致，status 区分） */
    private String errorJson(String message) {
        JSONObject err = new JSONObject();
        err.put("status", "error");
        err.put("message", message);
        return err.toJSONString();
    }

    // ==================== JTS 本地差异分析 ====================

    /**
     * 本地差异分析：f1 每个要素几何 减去 f2 全部要素的联合 mask。
     * 返回 GeoJSON FeatureCollection（保留 layer1 属性）。
     */
    private String localDifference(String f1, String f2) {
        try {
            JSONObject fc1 = JSON.parseObject(f1);
            JSONObject fc2 = JSON.parseObject(f2);
            JSONArray feats1 = fc1.getJSONArray("features");
            JSONArray feats2 = fc2.getJSONArray("features");
            if (feats1 == null || feats1.isEmpty()) {
                return null;
            }

            // layer2 联合 mask（空则相当于不裁剪）
            org.locationtech.jts.geom.Geometry mask = null;
            if (feats2 != null) {
                for (int i = 0; i < feats2.size(); i++) {
                    JSONObject g = feats2.getJSONObject(i).getJSONObject("geometry");
                    org.locationtech.jts.geom.Geometry geom = jtsGeometry(g);
                    if (geom == null || geom.isEmpty()) {
                        continue;
                    }
                    mask = (mask == null) ? geom : mask.union(geom);
                }
            }
            if (mask == null || mask.isEmpty()) {
                // 无 mask：差异=原图层
                return f1;
            }

            org.locationtech.jts.geom.GeometryFactory gf = new org.locationtech.jts.geom.GeometryFactory();
            JSONObject out = new JSONObject();
            out.put("type", "FeatureCollection");
            JSONArray outFeats = new JSONArray();
            for (int i = 0; i < feats1.size(); i++) {
                JSONObject feat = feats1.getJSONObject(i);
                org.locationtech.jts.geom.Geometry geom = jtsGeometry(feat.getJSONObject("geometry"));
                if (geom == null || geom.isEmpty()) {
                    continue;
                }
                org.locationtech.jts.geom.Geometry diff = geom.difference(mask);
                if (diff == null || diff.isEmpty()) {
                    continue;
                }
                JSONObject nf = new JSONObject();
                nf.put("type", "Feature");
                nf.put("properties", feat.getJSONObject("properties"));
                nf.put("geometry", geoJsonGeometry(diff, gf));
                outFeats.add(nf);
            }
            out.put("features", outFeats);
            return out.toJSONString();
        } catch (Exception e) {
            return null;
        }
    }

    /** GeoJSON geometry -> JTS Geometry（Point/LineString/Polygon 及 Multi 系） */
    private org.locationtech.jts.geom.Geometry jtsGeometry(JSONObject geom) {
        if (geom == null) {
            return null;
        }
        try {
            org.locationtech.jts.geom.GeometryFactory gf = new org.locationtech.jts.geom.GeometryFactory();
            String type = geom.getString("type");
            Object coords = geom.get("coordinates");
            switch (type) {
                case "Point":
                    JSONArray pt = (JSONArray) coords;
                    return gf.createPoint(new org.locationtech.jts.geom.Coordinate(
                            pt.getDouble(0), pt.getDouble(1)));
                case "LineString":
                    return gf.createLineString(jtsCoords((JSONArray) coords));
                case "Polygon":
                    JSONArray rings = (JSONArray) coords;
                    return gf.createPolygon(jtsRing(gf, rings.getJSONArray(0)), jtsHoles(gf, rings));
                case "MultiPoint":
                    JSONArray mps = (JSONArray) coords;
                    org.locationtech.jts.geom.Point[] pts = new org.locationtech.jts.geom.Point[mps.size()];
                    for (int i = 0; i < mps.size(); i++) {
                        JSONArray p = mps.getJSONArray(i);
                        pts[i] = gf.createPoint(new org.locationtech.jts.geom.Coordinate(
                                p.getDouble(0), p.getDouble(1)));
                    }
                    return gf.createMultiPoint(pts);
                case "MultiLineString":
                    JSONArray mls = (JSONArray) coords;
                    org.locationtech.jts.geom.LineString[] lines = new org.locationtech.jts.geom.LineString[mls.size()];
                    for (int i = 0; i < mls.size(); i++) {
                        lines[i] = gf.createLineString(jtsCoords(mls.getJSONArray(i)));
                    }
                    return gf.createMultiLineString(lines);
                case "MultiPolygon":
                    JSONArray mp = (JSONArray) coords;
                    org.locationtech.jts.geom.Polygon[] polys = new org.locationtech.jts.geom.Polygon[mp.size()];
                    for (int i = 0; i < mp.size(); i++) {
                        JSONArray polyRings = mp.getJSONArray(i);
                        polys[i] = gf.createPolygon(jtsRing(gf, polyRings.getJSONArray(0)), jtsHoles(gf, polyRings));
                    }
                    return gf.createMultiPolygon(polys);
                default:
                    return null;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private org.locationtech.jts.geom.Coordinate[] jtsCoords(JSONArray arr) {
        org.locationtech.jts.geom.Coordinate[] cs = new org.locationtech.jts.geom.Coordinate[arr.size()];
        for (int i = 0; i < arr.size(); i++) {
            JSONArray pair = arr.getJSONArray(i);
            cs[i] = new org.locationtech.jts.geom.Coordinate(pair.getDouble(0), pair.getDouble(1));
        }
        return cs;
    }

    private org.locationtech.jts.geom.LinearRing jtsRing(org.locationtech.jts.geom.GeometryFactory gf, JSONArray ring) {
        return gf.createLinearRing(jtsCoords(ring));
    }

    private org.locationtech.jts.geom.LinearRing[] jtsHoles(org.locationtech.jts.geom.GeometryFactory gf, JSONArray rings) {
        if (rings.size() <= 1) {
            return null;
        }
        org.locationtech.jts.geom.LinearRing[] holes = new org.locationtech.jts.geom.LinearRing[rings.size() - 1];
        for (int i = 1; i < rings.size(); i++) {
            holes[i - 1] = jtsRing(gf, rings.getJSONArray(i));
        }
        return holes;
    }

    /** JTS Geometry -> GeoJSON geometry（含 GeometryCollection 兜底） */
    private JSONObject geoJsonGeometry(org.locationtech.jts.geom.Geometry geom,
            org.locationtech.jts.geom.GeometryFactory gf) {
        JSONObject o = new JSONObject();
        o.put("type", geom.getGeometryType().replaceFirst("LinearRing", "Polygon"));
        if (geom instanceof org.locationtech.jts.geom.GeometryCollection
                && !(geom instanceof org.locationtech.jts.geom.MultiPoint)
                && !(geom instanceof org.locationtech.jts.geom.MultiLineString)
                && !(geom instanceof org.locationtech.jts.geom.MultiPolygon)) {
            // 混合类型集合：逐个递归
            JSONArray geoms = new JSONArray();
            for (int i = 0; i < geom.getNumGeometries(); i++) {
                geoms.add(geoJsonGeometry(geom.getGeometryN(i), gf));
            }
            o.put("geometries", geoms);
            return o;
        }
        o.put("coordinates", coordsToJson(geom.getCoordinates()));
        return o;
    }

    private JSONArray coordsToJson(org.locationtech.jts.geom.Coordinate[] cs) {
        JSONArray arr = new JSONArray();
        for (org.locationtech.jts.geom.Coordinate c : cs) {
            JSONArray pair = new JSONArray();
            pair.add(c.getX());
            pair.add(c.getY());
            arr.add(pair);
        }
        return arr;
    }
}

package com.ruoyi.ai.core;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.domain.GisLayer;
import com.ruoyi.gis.service.GisAnalysisService;
import com.ruoyi.gis.service.GisLayerService;
import com.ruoyi.gis.service.GisWorkspaceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * GIS 工具注册表
 * 将 ruoyi-gis 模块的既有服务能力包装为 OpenAI function calling 工具
 *
 * 设计原则：
 * 1. 只暴露只读与空间分析能力，不暴露删除/修改类操作，保证 Agent 调用边界安全
 * 2. 每个工具返回 JSON 字符串（LLM 友好），内部统一异常处理不抛出到循环外
 */
@Component
public class GisToolRegistry {

    private static final Logger log = LoggerFactory.getLogger(GisToolRegistry.class);

    @Autowired
    private GisLayerService layerService;

    @Autowired
    private GisAnalysisService analysisService;

    @Autowired
    private GisWorkspaceService workspaceService;

    /** 工具名 -> 执行体 */
    private final Map<String, ToolExecutor> executors = new LinkedHashMap<>();

    /** tools 数组，随注册自动构建 */
    private final JSONArray toolDefs = new JSONArray();

    public interface ToolExecutor {
        String execute(JSONObject args) throws Exception;
    }

    @PostConstruct
    public void init() {
        // 1. 查询图层列表
        register("list_layers", "查询平台上已发布的图层列表。可指定工作空间名称进行过滤，不指定则查询默认范围。返回图层名、类型、坐标系、边界范围。",
                new LinkedHashMap<String, Object>() {{
                    put("workspace", linkMap("type", "string", "description", "工作空间名称，可选"));
                }},
                null,
                args -> {
                    String ws = args.getString("workspace");
                    List<GisLayer> layers = layerService.listLayers(ws);
                    JSONArray arr = new JSONArray();
                    for (GisLayer l : layers) {
                        JSONObject o = new JSONObject();
                        o.put("name", l.getName());
                        o.put("workspace", l.getWorkspaceName());
                        o.put("title", l.getTitle());
                        o.put("type", l.getType());
                        o.put("srs", l.getSrs());
                        o.put("enabled", l.getEnabled());
                        o.put("bounds", l.getBounds());
                        arr.add(o);
                    }
                    JSONObject result = new JSONObject();
                    result.put("count", arr.size());
                    result.put("layers", arr);
                    return result.toJSONString();
                });

        // 2. 缓冲区分析
        register("buffer_analysis", "对指定图层做缓冲区分析（WPS gs:BufferFeatureCollection），并把结果自动发布为新图层（如图层名_buffer_50m），返回要素统计与已发布的图层全名，用户可在图层管理页预览。米制距离会自动换算为图层的经纬度单位。",
                new LinkedHashMap<String, Object>() {{
                    put("layer_name", linkMap("type", "string", "description", "图层全名，如 workspace:layername"));
                    put("distance", linkMap("type", "number", "description", "缓冲距离数值"));
                    put("unit", linkMap("type", "string", "description", "距离单位，默认 meters，可选 meters/degrees"));
                }},
                Arrays.asList("layer_name", "distance"),
                args -> {
                    String raw = analysisService.buffer(
                            args.getString("layer_name"),
                            args.getDoubleValue("distance"),
                            args.getString("unit"));
                    if (raw == null || raw.isEmpty()) {
                        JSONObject err = new JSONObject();
                        err.put("status", "error");
                        err.put("message", "缓冲区分析执行失败，请确认图层存在且为矢量图层");
                        return err.toJSONString();
                    }
                    // buffer() 已返回 {status, result, publishedLayer, featureCount} 包装
                    try {
                        JSONObject wrapped = JSON.parseObject(raw);
                        if (wrapped.containsKey("status")) {
                            // 内层 GeoJSON 可能很大，替换为统计摘要保护上下文
                            String inner = wrapped.getString("result");
                            if (inner != null && inner.length() > 3000) {
                                try {
                                    JSONObject fc = JSON.parseObject(inner);
                                    JSONArray feats = fc.getJSONArray("features");
                                    JSONObject summary = new JSONObject();
                                    if (feats != null && !feats.isEmpty()) {
                                        JSONObject g = feats.getJSONObject(0).getJSONObject("geometry");
                                        summary.put("first_geometry_type", g != null ? g.getString("type") : null);
                                        summary.put("first_properties", feats.getJSONObject(0).getJSONObject("properties"));
                                    }
                                    summary.put("full_geojson_bytes", inner.length());
                                    wrapped.put("result_summary", summary);
                                    wrapped.remove("result");
                                } catch (Exception ignore) {
                                    wrapped.put("result", inner.substring(0, 3000));
                                }
                            }
                            return wrapped.toJSONString();
                        }
                    } catch (Exception ignore) {
                        // 老格式（纯 GeoJSON）直接截断
                    }
                    JSONObject legacy = new JSONObject();
                    legacy.put("status", "success_raw");
                    legacy.put("result", raw.length() > 3000 ? raw.substring(0, 3000) : raw);
                    return legacy.toJSONString();
                });

        // 3. 相交分析（gs:IntersectionFeatureCollection，实测验证可用）
        register("intersection_analysis", "对两个图层做相交分析（gs:IntersectionFeatureCollection），返回两者重叠部分并合并属性，结果自动发布为新图层。约束：第一个图层(layer1)必须是线或面；点图层只能作为 layer2。两个图层需有空间重叠。",
                new LinkedHashMap<String, Object>() {{
                    put("layer1", linkMap("type", "string", "description", "第一个图层全名（workspace:layer，须为线或面）"));
                    put("layer2", linkMap("type", "string", "description", "第二个图层全名（workspace:layer）"));
                }},
                Arrays.asList("layer1", "layer2"),
                args -> wrapAnalysis(analysisService.intersection(
                        args.getString("layer1"), args.getString("layer2"))));

        // 4. 联合分析（gs:UnionFeatureCollection，实测验证可用）
        register("union_analysis", "对两个图层做联合分析（gs:UnionFeatureCollection），合并两者全部要素，结果自动发布为新图层。约束：两个图层的几何类型必须一致（如都是面或都是线），否则进程报错。",
                new LinkedHashMap<String, Object>() {{
                    put("layer1", linkMap("type", "string", "description", "第一个图层全名（workspace:layer）"));
                    put("layer2", linkMap("type", "string", "description", "第二个图层全名（workspace:layer，几何类型须与 layer1 一致）"));
                }},
                Arrays.asList("layer1", "layer2"),
                args -> wrapAnalysis(analysisService.union(
                        args.getString("layer1"), args.getString("layer2"))));

        // 5. 差异分析（JTS 本地实现：GeoServer 2.22 WPS 无 Difference 进程）
        register("difference_analysis", "对两个图层做差异分析：返回 layer1 中去除与 layer2 重叠后的部分，结果自动发布为新图层。约束：建议两图层均为面要素，效果最佳。",
                new LinkedHashMap<String, Object>() {{
                    put("layer1", linkMap("type", "string", "description", "被减的图层全名（workspace:layer，建议为面）"));
                    put("layer2", linkMap("type", "string", "description", "减去的图层全名（workspace:layer，建议为面）"));
                }},
                Arrays.asList("layer1", "layer2"),
                args -> wrapAnalysis(analysisService.difference(
                        args.getString("layer1"), args.getString("layer2"))));

        // 6. 区域统计（gs:RasterZonalStatistics，实测验证可用）
        register("zonal_statistics", "栅格区域统计（gs:RasterZonalStatistics）：按矢量分区统计栅格数据，每个分区返回 count/min/max/sum/avg。约束：raster_layer 必须是栅格(RASTER)类型图层；vector_layer 必须是面要素图层（点/线无法做分区）。",
                new LinkedHashMap<String, Object>() {{
                    put("raster_layer", linkMap("type", "string", "description", "栅格图层全名（workspace:layer，须为 RASTER 类型）"));
                    put("vector_layer", linkMap("type", "string", "description", "矢量分区图层全名（workspace:layer，须为面要素）"));
                }},
                Arrays.asList("raster_layer", "vector_layer"),
                args -> wrapAnalysis(analysisService.zonalStatistics(
                        args.getString("raster_layer"),
                        args.getString("vector_layer"),
                        args.getString("attribute"))));

        // 7. 查询工作空间列表
        register("list_workspaces", "查询平台的工作空间列表。",
                new LinkedHashMap<String, Object>(),
                null,
                args -> {
                    List<String> names = new ArrayList<>();
                    workspaceService.listWorkspaces().forEach(w -> names.add(w.getName()));
                    JSONObject result = new JSONObject();
                    result.put("count", names.size());
                    result.put("workspaces", names);
                    return result.toJSONString();
                });

        // 8. 获取图层 WMS 预览地址
        register("get_layer_preview_url", "获取指定图层的 WMS 预览 URL，可直接在浏览器打开查看地图。若图层边界无效（如 0,0,-1,-1）会自动回退到全球范围。",
                new LinkedHashMap<String, Object>() {{
                    put("workspace", linkMap("type", "string", "description", "工作空间名"));
                    put("layer_name", linkMap("type", "string", "description", "图层名"));
                }},
                Arrays.asList("workspace", "layer_name"),
                args -> {
                    JSONObject bounds = layerService.getLayerBounds(
                            args.getString("workspace"), args.getString("layer_name"));
                    String bbox = "";
                    if (bounds != null && !bounds.isEmpty()) {
                        double minx = bounds.getDoubleValue("minx");
                        double miny = bounds.getDoubleValue("miny");
                        double maxx = bounds.getDoubleValue("maxx");
                        double maxy = bounds.getDoubleValue("maxy");
                        // 无效边界（0,0,-1,-1 或退化框）回退全球范围，避免生成不可用的预览地址
                        if (maxx > minx && maxy > miny && !(minx == 0 && miny == 0 && maxx == -1 && maxy == -1)) {
                            bbox = minx + "," + miny + "," + maxx + "," + maxy;
                        }
                    }
                    String url = layerService.getWmsPreviewUrl(
                            args.getString("workspace"), args.getString("layer_name"), bbox, 768, 512);
                    JSONObject result = new JSONObject();
                    result.put("url", url);
                    result.put("bbox", bbox);
                    return result.toJSONString();
                });

        // 9. 图层深度诊断（元数据 + 字段结构 + 预览地址），供"AI 分析"场景按钮使用
        register("describe_layer", "深度诊断指定图层：返回类型、坐标系、边界范围、属性字段结构、WMS 预览地址、发布状态。用于图层分析与可视化建议。",
                new LinkedHashMap<String, Object>() {{
                    put("workspace", linkMap("type", "string", "description", "工作空间名"));
                    put("layer_name", linkMap("type", "string", "description", "图层名"));
                }},
                Arrays.asList("workspace", "layer_name"),
                args -> {
                    String ws = args.getString("workspace");
                    String ln = args.getString("layer_name");
                    JSONObject detail = new JSONObject();

                    GisLayer layer = layerService.getLayerDetail(ws, ln);
                    if (layer == null) {
                        detail.put("status", "not_found");
                        detail.put("message", "图层不存在: " + ws + ":" + ln);
                        return detail.toJSONString();
                    }
                    detail.put("status", "ok");
                    detail.put("name", layer.getName());
                    detail.put("title", layer.getTitle());
                    detail.put("type", layer.getType());
                    detail.put("srs", layer.getSrs());
                    detail.put("style", layer.getStyleName());
                    detail.put("enabled", layer.getEnabled());
                    detail.put("bounds", layer.getBounds());
                    detail.put("description", layer.getDescription());

                    // 矢量图层附带字段结构
                    if ("VECTOR".equalsIgnoreCase(layer.getType()) || "feature".equalsIgnoreCase(layer.getType())) {
                        try {
                            JSONObject ft = layerService.getFeatureTypeDetail(ws, ws, ln);
                            if (ft != null && !ft.isEmpty()) {
                                detail.put("feature_type", ft);
                            }
                        } catch (Exception ignore) {
                            // 字段结构获取失败不影响主体诊断
                        }
                    }

                    // 预览地址
                    try {
                        JSONObject bounds = layerService.getLayerBounds(ws, ln);
                        if (bounds != null && !bounds.isEmpty()) {
                            double minx = bounds.getDoubleValue("minx");
                            double miny = bounds.getDoubleValue("miny");
                            double maxx = bounds.getDoubleValue("maxx");
                            double maxy = bounds.getDoubleValue("maxy");
                            boolean valid = maxx > minx && maxy > miny
                                    && !(minx == 0 && miny == 0 && maxx == -1 && maxy == -1);
                            if (valid) {
                                String bbox = minx + "," + miny + "," + maxx + "," + maxy;
                                detail.put("preview_url", layerService.getWmsPreviewUrl(ws, ln, bbox, 768, 512));
                                detail.put("bbox", bbox);
                            } else {
                                detail.put("bounds_warning", "图层边界无效(" + minx + "," + miny + "," + maxx + "," + maxy
                                        + ")，几何可能缺失，预览地址不可用");
                            }
                        }
                    } catch (Exception ignore) {
                        // 预览地址获取失败不影响主体诊断
                    }
                    return detail.toJSONString();
                });

        log.info("AI 工具注册完成，共 {} 个 GIS 工具", executors.size());
    }

    private void register(String name, String desc, Map<String, Object> props,
                          List<String> required, ToolExecutor executor) {
        executors.put(name, executor);
        toolDefs.add(ChatMessages.toolDef(name, desc, props, required));
    }

    /** 执行工具，异常统一收敛为错误 JSON */
    public String execute(String toolName, String argsJson) {
        ToolExecutor executor = executors.get(toolName);
        if (executor == null) {
            return errorResult("未知工具: " + toolName);
        }
        try {
            JSONObject args = argsJson == null || argsJson.trim().isEmpty()
                    ? new JSONObject() : JSON.parseObject(argsJson);
            long start = System.currentTimeMillis();
            String result = executor.execute(args);
            log.info("AI 工具 {} 执行成功，耗时 {}ms", toolName, System.currentTimeMillis() - start);
            return result;
        } catch (Exception e) {
            log.error("AI 工具 {} 执行失败: {}", toolName, e.getMessage(), e);
            return errorResult(toolName + " 执行失败: " + e.getMessage());
        }
    }

    public JSONArray getToolDefs() {
        return toolDefs;
    }

    public boolean hasTool(String name) {
        return executors.containsKey(name);
    }

    private static JSONObject linkMap(Object... kv) {
        JSONObject o = new JSONObject();
        for (int i = 0; i < kv.length; i += 2) {
            o.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return o;
    }

    private String wrapAnalysis(String rawResult) {
        // WPS 原始结果可能为 XML 或字符串，包一层统一结构
        JSONObject result = new JSONObject();
        result.put("status", rawResult != null && !rawResult.isEmpty() ? "success" : "empty");
        result.put("result", rawResult);
        return result.toJSONString();
    }

    private String errorResult(String msg) {
        JSONObject result = new JSONObject();
        result.put("status", "error");
        result.put("message", msg);
        return result.toJSONString();
    }
}

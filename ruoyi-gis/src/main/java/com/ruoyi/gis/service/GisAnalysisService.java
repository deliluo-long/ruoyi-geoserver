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
     * 相交分析
     */
    public String intersection(String layer1, String layer2) {
        JSONObject params = new JSONObject();
        params.put("features1", layer1);
        params.put("features2", layer2);
        return executeWPSAnalysis("vec:Intersection", params.toJSONString());
    }

    /**
     * 并集分析
     */
    public String union(String layer1, String layer2) {
        JSONObject params = new JSONObject();
        params.put("features1", layer1);
        params.put("features2", layer2);
        return executeWPSAnalysis("vec:Union", params.toJSONString());
    }

    /**
     * 差异分析
     */
    public String difference(String layer1, String layer2) {
        JSONObject params = new JSONObject();
        params.put("features1", layer1);
        params.put("features2", layer2);
        return executeWPSAnalysis("vec:Difference", params.toJSONString());
    }

    /**
     * 区域统计分析
     */
    public String zonalStatistics(String rasterLayer, String vectorLayer, String attribute) {
        JSONObject params = new JSONObject();
        params.put("data", rasterLayer);
        params.put("zones", vectorLayer);
        params.put("attribute", attribute);
        return executeWPSAnalysis("ras:RasterZonalStatistics", params.toJSONString());
    }
}

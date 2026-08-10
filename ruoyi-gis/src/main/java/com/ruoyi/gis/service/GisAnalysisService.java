package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSON;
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
     * 缓冲区分析
     */
    public String buffer(String layerName, double distance, String unit) {
        JSONObject params = new JSONObject();
        params.put("features", layerName);
        params.put("distance", distance);
        params.put("unit", unit != null ? unit : "meters");
        return executeWPSAnalysis("vec:Buffer", params.toJSONString());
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

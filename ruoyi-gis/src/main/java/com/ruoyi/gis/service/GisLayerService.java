package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.client.GeoServerRestClient;
import com.ruoyi.gis.domain.GisLayer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GisLayerService {

    @Autowired
    private GeoServerRestClient restClient;

    public List<GisLayer> listLayers(String workspaceName) {
        List<GisLayer> result = new ArrayList<>();
        List<JSONObject> layers = restClient.getLayers(workspaceName);
        if (layers != null) {
            for (JSONObject layer : layers) {
                GisLayer gisLayer = new GisLayer();
                gisLayer.setName(layer.getString("name"));
                gisLayer.setWorkspaceName(layer.getString("workspace"));
                gisLayer.setTitle(layer.getString("title"));
                gisLayer.setType(layer.getString("type"));
                gisLayer.setSrs(layer.getString("srs"));
                gisLayer.setEnabled(layer.getBoolean("enabled"));
                // 组合边界范围
                Double minx = layer.getDouble("minx");
                if (minx != null) {
                    String bounds = minx + "," + layer.getDouble("miny") + ","
                            + layer.getDouble("maxx") + "," + layer.getDouble("maxy");
                    gisLayer.setBounds(bounds);
                }
                result.add(gisLayer);
            }
        }
        return result;
    }

    public GisLayer getLayer(String workspaceName, String layerName) {
        JSONObject layer = restClient.getLayerInfo(layerName);
        if (layer != null) {
            GisLayer gisLayer = new GisLayer();
            gisLayer.setName(layer.getString("name"));
            gisLayer.setTitle(layer.getString("title"));
            gisLayer.setEnabled(layer.getBoolean("enabled"));
            return gisLayer;
        }
        return null;
    }

    public GisLayer getLayerDetail(String workspaceName, String layerName) {
        JSONObject layer = restClient.getLayerDetail(workspaceName, layerName);
        if (layer != null) {
            GisLayer gisLayer = new GisLayer();
            gisLayer.setName(layer.getString("name"));
            gisLayer.setTitle(layer.getString("title"));
            gisLayer.setEnabled(layer.getBoolean("enabled"));
            gisLayer.setSrs(layer.getString("srs"));
            
            JSONObject bounds = restClient.getLayerBounds(workspaceName, layerName);
            if (bounds != null && !bounds.isEmpty()) {
                String bbox = bounds.getDoubleValue("minx") + "," +
                              bounds.getDoubleValue("miny") + "," +
                              bounds.getDoubleValue("maxx") + "," +
                              bounds.getDoubleValue("maxy");
                gisLayer.setBounds(bbox);
            }
            return gisLayer;
        }
        return null;
    }

    public boolean deleteLayer(String workspaceName, String layerName) {
        return restClient.deleteLayer(workspaceName, layerName);
    }

    public String getWmsPreviewUrl(String workspace, String layerName, String bbox, int width, int height) {
        return restClient.getWmsPreviewUrl(workspace, layerName, bbox, width, height);
    }

    public String getWfsUrl(String workspace, String layerName) {
        return restClient.getWfsUrl(workspace, layerName, null);
    }

    public JSONObject getLayerBounds(String workspace, String layerName) {
        return restClient.getLayerBounds(workspace, layerName);
    }

    public boolean deleteLayer(String workspaceName, String layerName, boolean recurse) {
        return restClient.deleteLayer(workspaceName, layerName, recurse);
    }

    // ==================== 新增功能方法 ====================

    /**
     * 发布矢量图层
     */
    public boolean publishFeatureLayer(String workspace, String storeName, String layerName, String title, String srs) {
        // 确保图层名称使用要素名称
        return restClient.publishFeatureLayer(workspace, storeName, layerName, title != null ? title : layerName, srs != null ? srs : "EPSG:4326");
    }

    /**
     * 发布栅格图层
     */
    public boolean publishRasterLayer(String workspace, String storeName, String coverageName, String title, String srs) {
        return restClient.publishRasterLayer(workspace, storeName, coverageName, title != null ? title : coverageName, srs != null ? srs : "EPSG:4326");
    }

    /**
     * 更新图层配置
     */
    public boolean updateLayer(String workspace, String layerName, String title, Boolean enabled, String defaultStyle) {
        return restClient.updateLayer(workspace, layerName, title, enabled, defaultStyle);
    }

    /**
     * 更新要素类型配置
     */
    public boolean updateFeatureType(String workspace, String storeName, String featureTypeName, String srs, String nativeName) {
        return restClient.updateFeatureType(workspace, storeName, featureTypeName, srs, nativeName);
    }

    /**
     * 获取要素类型详情
     */
    public JSONObject getFeatureTypeDetail(String workspace, String storeName, String featureTypeName) {
        return restClient.getFeatureType(workspace, storeName, featureTypeName);
    }

    /**
     * 批量发布图层
     */
    public int batchPublishLayers(String workspace, String storeName, List<String> layerNames, String srs) {
        int successCount = 0;
        for (String layerName : layerNames) {
            if (publishFeatureLayer(workspace, storeName, layerName, layerName, srs)) {
                successCount++;
            }
        }
        return successCount;
    }

    /**
     * 批量删除图层
     */
    public int batchDeleteLayers(String workspace, List<String> layerNames, boolean recurse) {
        int successCount = 0;
        for (String layerName : layerNames) {
            if (deleteLayer(workspace, layerName, recurse)) {
                successCount++;
            }
        }
        return successCount;
    }
}

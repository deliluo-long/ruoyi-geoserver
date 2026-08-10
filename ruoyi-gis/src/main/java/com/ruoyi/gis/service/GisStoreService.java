package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.client.GeoServerRestClient;
import com.ruoyi.gis.domain.GisStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GisStoreService {

    @Autowired
    private GeoServerRestClient restClient;

    public List<GisStore> listDataStores(String workspaceName) {
        List<GisStore> result = new ArrayList<>();
        if (workspaceName == null || workspaceName.isEmpty()) {
            return result;
        }
        List<JSONObject> stores = restClient.getDataStores(workspaceName);
        if (stores != null) {
            for (JSONObject store : stores) {
                GisStore gisStore = new GisStore();
                gisStore.setName(store.getString("name"));
                gisStore.setWorkspaceName(workspaceName);
                gisStore.setType("VECTOR");
                result.add(gisStore);
            }
        }
        return result;
    }

    public GisStore getDataStoreDetail(String workspace, String storeName) {
        JSONObject store = restClient.getDataStoreDetail(workspace, storeName);
        if (store != null) {
            GisStore gisStore = new GisStore();
            gisStore.setName(store.getString("name"));
            gisStore.setWorkspaceName(workspace);
            gisStore.setType("VECTOR");
            gisStore.setEnabled(store.getBoolean("enabled"));
            return gisStore;
        }
        return null;
    }

    public boolean createShapefileStore(String workspace, String storeName, String shapefilePath) {
        return restClient.createShapefileDataStore(workspace, storeName, shapefilePath);
    }

    public boolean createPostGISStore(String workspace, String storeName, JSONObject params) {
        return restClient.createPostGISDataStore(workspace, storeName, params);
    }

    public List<GisStore> listCoverageStores(String workspaceName) {
        List<GisStore> result = new ArrayList<>();
        if (workspaceName == null || workspaceName.isEmpty()) {
            return result;
        }
        List<JSONObject> stores = restClient.getCoverageStores(workspaceName);
        if (stores != null) {
            for (JSONObject store : stores) {
                GisStore gisStore = new GisStore();
                gisStore.setName(store.getString("name"));
                gisStore.setWorkspaceName(workspaceName);
                gisStore.setType("RASTER");
                result.add(gisStore);
            }
        }
        return result;
    }

    public List<GisStore> listAllStores(String workspaceName) {
        List<GisStore> result = new ArrayList<>();
        result.addAll(listDataStores(workspaceName));
        result.addAll(listCoverageStores(workspaceName));
        return result;
    }

    public boolean deleteDataStore(String workspaceName, String storeName) {
        return restClient.deleteDataStore(workspaceName, storeName);
    }

    public boolean deleteCoverageStore(String workspaceName, String storeName) {
        return restClient.deleteCoverageStore(workspaceName, storeName);
    }

    // ==================== 新增功能方法 ====================

    /**
     * 创建 GeoTIFF 存储
     */
    public boolean createGeoTiffStore(String workspace, String storeName, String geoTiffPath) {
        return restClient.createGeoTiffStore(workspace, storeName, geoTiffPath);
    }

    /**
     * 创建影像镶嵌存储
     */
    public boolean createImageMosaicStore(String workspace, String storeName, String mosaicDir) {
        return restClient.createImageMosaicStore(workspace, storeName, mosaicDir);
    }

    /**
     * 发布 Coverage 图层
     */
    public boolean publishCoverage(String workspace, String storeName, String coverageName, String title, String srs) {
        return restClient.publishCoverage(workspace, storeName, coverageName, title, srs);
    }
}

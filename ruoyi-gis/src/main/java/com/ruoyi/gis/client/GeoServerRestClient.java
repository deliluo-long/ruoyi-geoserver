package com.ruoyi.gis.client;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.config.GeoServerConfig;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.UsernamePasswordCredentials;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpDelete;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.client.methods.HttpPost;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class GeoServerRestClient {

    private static final Logger log = LoggerFactory.getLogger(GeoServerRestClient.class);

    @Autowired
    private GeoServerConfig config;

    private CloseableHttpClient getHttpClient() {
        BasicCredentialsProvider provider = new BasicCredentialsProvider();
        provider.setCredentials(
                new AuthScope(AuthScope.ANY_HOST, AuthScope.ANY_PORT),
                new UsernamePasswordCredentials(config.getUsername(), config.getPassword()));
        return HttpClients.custom()
                .setDefaultCredentialsProvider(provider)
                .build();
    }

    public List<String> getWorkspaces() {
        List<String> result = new ArrayList<>();
        String url = config.getGeoServerUrl() + "/rest/workspaces.json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                JSONObject workspaces = obj.getJSONObject("workspaces");
                if (workspaces != null) {
                    JSONArray arr = workspaces.getJSONArray("workspace");
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject ws = arr.getJSONObject(i);
                            result.add(ws.getString("name"));
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to get workspaces", e);
        }
        return result;
    }

    public boolean createWorkspace(String name, String uri) {
        String url = config.getGeoServerUrl() + "/rest/workspaces";
        String body = "<workspace><name>" + name + "</name><uri>" + uri + "</uri></workspace>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "application/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 201;
            }
        } catch (Exception e) {
            log.error("Failed to create workspace", e);
        }
        return false;
    }

    public boolean deleteWorkspace(String name) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + name + "?recurse=true";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpDelete request = new HttpDelete(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to delete workspace", e);
        }
        return false;
    }

    public boolean existsWorkspace(String name) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + name + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to check workspace", e);
        }
        return false;
    }

    public List<JSONObject> getLayers(String workspaceName) {
        List<JSONObject> result = new ArrayList<>();
        String url;
        if (workspaceName != null && !workspaceName.isEmpty()) {
            url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/layers.json";
        } else {
            url = config.getGeoServerUrl() + "/rest/layers.json";
        }
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                if (statusCode == 200) {
                    String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                    JSONObject obj = JSON.parseObject(json);
                    JSONObject layers = obj.getJSONObject("layers");
                    if (layers != null) {
                        JSONArray arr = layers.getJSONArray("layer");
                        if (arr != null) {
                            for (int i = 0; i < arr.size(); i++) {
                                JSONObject layer = arr.getJSONObject(i);
                                String layerName = layer.getString("name");
                                JSONObject layerInfo = new JSONObject();
                                layerInfo.put("name", layerName);
                                layerInfo.put("workspace", workspaceName);

                                // 列表API只返回name和href，需要查询详情获取title/srs/enabled/bounds
                                JSONObject detail = getLayerDetail(workspaceName, layerName);
                                if (detail != null) {
                                    layerInfo.put("type", detail.getString("type"));
                                    // 从resource链接获取featureType/coverage详情
                                    JSONObject resource = detail.getJSONObject("resource");
                                    if (resource != null) {
                                        String resourceHref = resource.getString("href");
                                        if (resourceHref != null && !resourceHref.isEmpty()) {
                                            JSONObject ftJson = fetchJson(resourceHref);
                                            if (ftJson != null) {
                                                // 可能是featureType或coverage
                                                JSONObject ft = ftJson.getJSONObject("featureType");
                                                if (ft == null) {
                                                    ft = ftJson.getJSONObject("coverage");
                                                }
                                                if (ft != null) {
                                                    layerInfo.put("title", ft.getString("title"));
                                                    layerInfo.put("srs", ft.getString("srs"));
                                                    layerInfo.put("enabled", ft.getBooleanValue("enabled"));
                                                    // 提取边界范围
                                                    JSONObject bbox = ft.getJSONObject("latLonBoundingBox");
                                                    if (bbox == null) {
                                                        bbox = ft.getJSONObject("nativeBoundingBox");
                                                    }
                                                    if (bbox != null) {
                                                        layerInfo.put("minx", bbox.getDouble("minx"));
                                                        layerInfo.put("miny", bbox.getDouble("miny"));
                                                        layerInfo.put("maxx", bbox.getDouble("maxx"));
                                                        layerInfo.put("maxy", bbox.getDouble("maxy"));
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                result.add(layerInfo);
                                log.debug("Loaded layer: {}", layerName);
                            }
                        }
                    }
                } else {
                    log.error("Failed to get layers, status code: {}", statusCode);
                }
            }
        } catch (Exception e) {
            log.error("Failed to get layers", e);
        }
        return result;
    }

    /**
     * 从GeoServer REST API的href链接中提取工作空间名称
     * href格式:
     * http://localhost:8081/geoserver/rest/workspaces/{workspace}/layers/{layer}.json
     */
    private String extractWorkspaceFromHref(String href) {
        if (href == null || href.isEmpty()) {
            return null;
        }
        try {
            // 提取 /workspaces/{workspace}/layers/ 部分
            int wsIndex = href.indexOf("/workspaces/");
            if (wsIndex >= 0) {
                String afterWs = href.substring(wsIndex + "/workspaces/".length());
                int layersIndex = afterWs.indexOf("/layers/");
                if (layersIndex > 0) {
                    return afterWs.substring(0, layersIndex);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract workspace from href: {}", href);
        }
        return null;
    }

    /**
     * 从指定URL获取JSON数据（用于查询featureType/coverage详情）
     */
    private JSONObject fetchJson(String url) {
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                if (response.getStatusLine().getStatusCode() == 200) {
                    String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                    return JSON.parseObject(json);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch JSON from: {}", url);
        }
        return null;
    }

    public JSONObject getLayerInfo(String layerName) {
        String url = config.getGeoServerUrl() + "/rest/layers/" + layerName + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                JSONObject layer = obj.getJSONObject("layer");
                JSONObject result = new JSONObject();
                result.put("name", layer.getString("name"));
                result.put("title", layer.getString("title"));
                result.put("enabled", layer.getBoolean("enabled"));
                return result;
            }
        } catch (Exception e) {
            log.error("Failed to get layer info", e);
        }
        return null;
    }

    public JSONObject getLayerDetail(String workspace, String layerName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/layers/" + layerName + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                return obj.getJSONObject("layer");
            }
        } catch (Exception e) {
            log.error("Failed to get layer detail", e);
        }
        return null;
    }

    public JSONObject getFeatureType(String workspace, String storeName, String featureTypeName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName
                + "/featuretypes/" + featureTypeName + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                return obj.getJSONObject("featureType");
            }
        } catch (Exception e) {
            log.error("Failed to get feature type", e);
        }
        return null;
    }

    public boolean deleteLayer(String workspaceName, String layerName) {
        return deleteLayer(workspaceName, layerName, false);
    }

    public boolean deleteLayer(String workspaceName, String layerName, boolean recurse) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/layers/" + layerName
                + "?recurse=" + recurse;
        try (CloseableHttpClient client = getHttpClient()) {
            HttpDelete request = new HttpDelete(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to delete layer", e);
        }
        return false;
    }

    public List<JSONObject> getDataStores(String workspaceName) {
        List<JSONObject> result = new ArrayList<>();
        if (workspaceName == null || workspaceName.isEmpty()) {
            return result;
        }
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/datastores.json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                JSONObject dataStores = obj.getJSONObject("dataStores");
                if (dataStores != null) {
                    JSONArray arr = dataStores.getJSONArray("dataStore");
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject store = arr.getJSONObject(i);
                            JSONObject storeInfo = new JSONObject();
                            storeInfo.put("name", store.getString("name"));
                            storeInfo.put("href", store.getString("href"));
                            result.add(storeInfo);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to get datastores", e);
        }
        return result;
    }

    public JSONObject getDataStoreDetail(String workspace, String storeName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                return obj.getJSONObject("dataStore");
            }
        } catch (Exception e) {
            log.error("Failed to get datastore detail", e);
        }
        return null;
    }

    public boolean createShapefileDataStore(String workspace, String storeName, String shapefilePath) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName
                + "/external.shp";
        String cleanPath = shapefilePath.trim().replaceAll("^\"|\"$", "");
        String path = cleanPath.replace("\\", "/");
        // 对中文路径进行URL编码，使用URI构造生成ASCII编码的file URL
        String body;
        try {
            URI uri = new URI("file", "", "/" + path, null);
            body = uri.toASCIIString();
        } catch (URISyntaxException e) {
            log.warn("Failed to encode shapefile path, fallback to plain path: {}", e.getMessage());
            body = "file:///" + path;
        }
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPut request = new HttpPut(url);
            request.setHeader("Content-Type", "text/plain");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                if (statusCode != 201) {
                    String respBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                    log.error("Failed to create shapefile datastore, status: {}, response: {}", statusCode, respBody);
                }
                return statusCode == 201;
            }
        } catch (Exception e) {
            log.error("Failed to create shapefile datastore", e);
        }
        return false;
    }

    public boolean createPostGISDataStore(String workspace, String storeName, JSONObject params) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores";
        String body = "<dataStore><name>" + storeName + "</name>" +
                "<connectionParameters>" +
                "<host>" + params.getString("host") + "</host>" +
                "<port>" + params.getString("port") + "</port>" +
                "<database>" + params.getString("database") + "</database>" +
                "<user>" + params.getString("user") + "</user>" +
                "<passwd>" + params.getString("password") + "</passwd>" +
                "<dbtype>postgis</dbtype>" +
                "</connectionParameters></dataStore>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "application/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 201;
            }
        } catch (Exception e) {
            log.error("Failed to create postgis datastore", e);
        }
        return false;
    }

    public boolean deleteDataStore(String workspaceName, String storeName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/datastores/" + storeName
                + "?recurse=true";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpDelete request = new HttpDelete(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to delete datastore", e);
        }
        return false;
    }

    public List<JSONObject> getCoverageStores(String workspaceName) {
        List<JSONObject> result = new ArrayList<>();
        if (workspaceName == null || workspaceName.isEmpty()) {
            return result;
        }
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/coveragestores.json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                JSONObject coverageStores = obj.getJSONObject("coverageStores");
                if (coverageStores != null) {
                    JSONArray arr = coverageStores.getJSONArray("coverageStore");
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject store = arr.getJSONObject(i);
                            JSONObject storeInfo = new JSONObject();
                            storeInfo.put("name", store.getString("name"));
                            storeInfo.put("href", store.getString("href"));
                            result.add(storeInfo);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to get coveragestores", e);
        }
        return result;
    }

    public boolean deleteCoverageStore(String workspaceName, String storeName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/coveragestores/" + storeName
                + "?recurse=true";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpDelete request = new HttpDelete(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to delete coveragestore", e);
        }
        return false;
    }

    public List<JSONObject> getStyles() {
        List<JSONObject> result = new ArrayList<>();
        String url = config.getGeoServerUrl() + "/rest/styles.json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                JSONObject styles = obj.getJSONObject("styles");
                if (styles != null) {
                    JSONArray arr = styles.getJSONArray("style");
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject style = arr.getJSONObject(i);
                            JSONObject styleInfo = new JSONObject();
                            styleInfo.put("name", style.getString("name"));
                            styleInfo.put("href", style.getString("href"));
                            result.add(styleInfo);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to get styles", e);
        }
        return result;
    }

    public String getStyleSld(String styleName) {
        String url = config.getGeoServerUrl() + "/rest/styles/" + styleName + ".sld";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            log.error("Failed to get style sld", e);
        }
        return "";
    }

    public boolean createStyle(String styleName, String sldContent) {
        String url = config.getGeoServerUrl() + "/rest/styles?name=" + styleName;
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "application/vnd.ogc.sld+xml");
            request.setEntity(new StringEntity(sldContent, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 201;
            }
        } catch (Exception e) {
            log.error("Failed to create style", e);
        }
        return false;
    }

    public boolean updateStyle(String styleName, String sldContent) {
        String url = config.getGeoServerUrl() + "/rest/styles/" + styleName;
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPut request = new HttpPut(url);
            request.setHeader("Content-Type", "application/vnd.ogc.sld+xml");
            request.setEntity(new StringEntity(sldContent, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to update style", e);
        }
        return false;
    }

    public boolean deleteStyle(String styleName) {
        String url = config.getGeoServerUrl() + "/rest/styles/" + styleName + "?purge=true";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpDelete request = new HttpDelete(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to delete style", e);
        }
        return false;
    }

    public List<JSONObject> getLayerGroups(String workspaceName) {
        List<JSONObject> result = new ArrayList<>();
        String url;
        if (workspaceName != null && !workspaceName.isEmpty()) {
            url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/layergroups.json";
        } else {
            url = config.getGeoServerUrl() + "/rest/layergroups.json";
        }
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                JSONObject layerGroups = obj.getJSONObject("layerGroups");
                if (layerGroups != null) {
                    JSONArray arr = layerGroups.getJSONArray("layerGroup");
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject group = arr.getJSONObject(i);
                            JSONObject groupInfo = new JSONObject();
                            groupInfo.put("name", group.getString("name"));
                            groupInfo.put("href", group.getString("href"));
                            result.add(groupInfo);
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to get layer groups", e);
        }
        return result;
    }

    public JSONObject getLayerGroupInfo(String workspaceName, String groupName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/layergroups/" + groupName
                + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                return obj.getJSONObject("layerGroup");
            }
        } catch (Exception e) {
            log.error("Failed to get layer group info", e);
        }
        return null;
    }

    public boolean deleteLayerGroup(String workspaceName, String groupName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspaceName + "/layergroups/" + groupName;
        try (CloseableHttpClient client = getHttpClient()) {
            HttpDelete request = new HttpDelete(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to delete layer group", e);
        }
        return false;
    }

    public String getWmsPreviewUrl(String workspace, String layerName, String bbox, int width, int height) {
        if (bbox == null || bbox.isEmpty()) {
            bbox = "-180,-90,180,90";
        }
        return config.getGeoServerUrl() + "/wms?service=WMS&version=1.1.0&request=GetMap" +
                "&layers=" + workspace + ":" + layerName +
                "&bbox=" + bbox +
                "&width=" + width +
                "&height=" + height +
                "&srs=EPSG:4326" +
                "&format=image/png" +
                "&transparent=true";
    }

    public String getWfsUrl(String workspace, String layerName, String outputFormat) {
        if (outputFormat == null || outputFormat.isEmpty()) {
            outputFormat = "application/json";
        }
        return config.getGeoServerUrl() + "/wfs?service=WFS&version=1.0.0&request=GetFeature" +
                "&typeName=" + workspace + ":" + layerName +
                "&outputFormat=" + outputFormat;
    }

    public String getCapabilities(String serviceType) {
        String url = config.getGeoServerUrl() + "/" + serviceType.toLowerCase() + "?service="
                + serviceType.toUpperCase() + "&version=1.1.0&request=GetCapabilities";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            log.error("Failed to get capabilities", e);
        }
        return "";
    }

    public boolean testConnection() {
        String url = config.getGeoServerUrl() + "/rest/about/version.json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to test connection", e);
        }
        return false;
    }

    public String getGeoServerUrl() {
        return config.getGeoServerUrl();
    }

    public JSONObject getLayerBounds(String workspace, String layerName) {
        JSONObject result = new JSONObject();
        try {
            JSONObject layerDetail = getLayerDetail(workspace, layerName);
            if (layerDetail != null) {
                String resourceHref = null;
                // GeoServer REST API 返回的 resource 字段可能是 JSON 对象（含 href）或字符串 URL
                JSONObject resourceObj = layerDetail.getJSONObject("resource");
                if (resourceObj != null) {
                    resourceHref = resourceObj.getString("href");
                } else {
                    resourceHref = layerDetail.getString("resource");
                }
                if (resourceHref != null) {
                    // 处理不同的资源类型 (featureType 或 coverage)
                    String resourceUrl = resourceHref.endsWith(".json") ? resourceHref : resourceHref + ".json";
                    try (CloseableHttpClient client = getHttpClient()) {
                        HttpGet request = new HttpGet(resourceUrl);
                        request.setHeader("Accept", "application/json");
                        try (CloseableHttpResponse response = client.execute(request)) {
                            String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                            JSONObject obj = JSON.parseObject(json);

                            // 尝试获取 featureType
                            JSONObject featureType = obj.getJSONObject("featureType");
                            if (featureType != null) {
                                extractBounds(featureType, result);
                            } else {
                                // 尝试获取 coverage
                                JSONObject coverage = obj.getJSONObject("coverage");
                                if (coverage != null) {
                                    extractBounds(coverage, result);
                                }
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.error("Failed to get layer bounds", e);
        }
        return result;
    }

    private void extractBounds(JSONObject resource, JSONObject result) {
        JSONObject latLonBoundingBox = resource.getJSONObject("latLonBoundingBox");
        if (latLonBoundingBox != null) {
            result.put("minx", latLonBoundingBox.getDoubleValue("minx"));
            result.put("miny", latLonBoundingBox.getDoubleValue("miny"));
            result.put("maxx", latLonBoundingBox.getDoubleValue("maxx"));
            result.put("maxy", latLonBoundingBox.getDoubleValue("maxy"));
            result.put("crs", "EPSG:4326");
        }
        JSONObject nativeBoundingBox = resource.getJSONObject("nativeBoundingBox");
        if (nativeBoundingBox != null) {
            result.put("nativeMinx", nativeBoundingBox.getDoubleValue("minx"));
            result.put("nativeMiny", nativeBoundingBox.getDoubleValue("miny"));
            result.put("nativeMaxx", nativeBoundingBox.getDoubleValue("maxx"));
            result.put("nativeMaxy", nativeBoundingBox.getDoubleValue("maxy"));
            result.put("nativeCrs", resource.getString("srs"));
        }
    }

    // ==================== 新增功能方法 ====================

    /**
     * 发布矢量图层
     */
    public boolean publishFeatureLayer(String workspace, String storeName, String layerName, String title, String srs) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName
                + "/featuretypes";
        String body = "<featureType>" +
                "<name>" + layerName + "</name>" +
                "<title>" + title + "</title>" +
                "<srs>" + srs + "</srs>" +
                "<enabled>true</enabled>" +
                "</featureType>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "application/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                log.info("Publish feature layer {} status: {}", layerName, statusCode);
                return statusCode == 201;
            }
        } catch (Exception e) {
            log.error("Failed to publish feature layer", e);
        }
        return false;
    }

    /**
     * 发布栅格图层
     */
    public boolean publishRasterLayer(String workspace, String storeName, String coverageName, String title,
            String srs) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/coveragestores/" + storeName
                + "/coverages";
        String body = "<coverage>" +
                "<name>" + coverageName + "</name>" +
                "<title>" + title + "</title>" +
                "<srs>" + srs + "</srs>" +
                "<enabled>true</enabled>" +
                "</coverage>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "application/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                log.info("Publish raster layer {} status: {}", coverageName, statusCode);
                return statusCode == 201;
            }
        } catch (Exception e) {
            log.error("Failed to publish raster layer", e);
        }
        return false;
    }

    /**
     * 更新图层配置
     */
    public boolean updateLayer(String workspace, String layerName, String title, Boolean enabled, String defaultStyle) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/layers/" + layerName;
        StringBuilder body = new StringBuilder("<layer>");
        if (title != null) {
            body.append("<title>").append(title).append("</title>");
        }
        if (enabled != null) {
            body.append("<enabled>").append(enabled).append("</enabled>");
        }
        if (defaultStyle != null) {
            body.append("<defaultStyle><name>").append(defaultStyle).append("</name></defaultStyle>");
        }
        body.append("</layer>");
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPut request = new HttpPut(url);
            request.setHeader("Content-Type", "application/xml");
            request.setEntity(new StringEntity(body.toString(), StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to update layer", e);
        }
        return false;
    }

    /**
     * 更新要素类型配置
     */
    public boolean updateFeatureType(String workspace, String storeName, String featureTypeName, String srs,
            String nativeName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName
                + "/featuretypes/" + featureTypeName;
        String body = "<featureType>" +
                (srs != null ? "<srs>" + srs + "</srs>" : "") +
                (nativeName != null ? "<nativeName>" + nativeName + "</nativeName>" : "") +
                "</featureType>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPut request = new HttpPut(url);
            request.setHeader("Content-Type", "application/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to update feature type", e);
        }
        return false;
    }

    /**
     * 创建 GeoTIFF 存储
     */
    public boolean createGeoTiffStore(String workspace, String storeName, String geoTiffPath) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/coveragestores/" + storeName
                + "/external.geotiff";
        String cleanPath = geoTiffPath.trim().replaceAll("^\"|\"$", "");
        String body = "file:///" + cleanPath.replace("\\", "/");
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPut request = new HttpPut(url);
            request.setHeader("Content-Type", "text/plain");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 201;
            }
        } catch (Exception e) {
            log.error("Failed to create geotiff store", e);
        }
        return false;
    }

    /**
     * 创建影像镶嵌存储
     */
    public boolean createImageMosaicStore(String workspace, String storeName, String mosaicDir) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/coveragestores/" + storeName
                + "/external.shp?configure=none";
        String body = "file://" + mosaicDir;
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPut request = new HttpPut(url);
            request.setHeader("Content-Type", "text/plain");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 201;
            }
        } catch (Exception e) {
            log.error("Failed to create image mosaic store", e);
        }
        return false;
    }

    /**
     * 发布栅格 coverage
     */
    public boolean publishCoverage(String workspace, String storeName, String coverageName, String title, String srs) {
        return publishRasterLayer(workspace, storeName, coverageName, title, srs);
    }

    /**
     * 创建图层组
     */
    public boolean createLayerGroup(String workspace, String groupName, String title, List<String> layerNames,
            String bounds) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/layergroups";
        // GeoServer REST API 要求使用 <publishables><published type="layer"> 结构
        StringBuilder layersXml = new StringBuilder("<publishables>");
        for (String layerName : layerNames) {
            layersXml.append("<published type=\"layer\"><name>").append(workspace).append(":").append(layerName)
                    .append("</name></published>");
        }
        layersXml.append("</publishables>");
        StringBuilder boundsXml = new StringBuilder();
        if (bounds != null && !bounds.isEmpty()) {
            String[] bbox = bounds.split(",");
            if (bbox.length == 4) {
                boundsXml.append("<bounds>")
                        .append("<minx>").append(bbox[0]).append("</minx>")
                        .append("<miny>").append(bbox[1]).append("</miny>")
                        .append("<maxx>").append(bbox[2]).append("</maxx>")
                        .append("<maxy>").append(bbox[3]).append("</maxy>")
                        .append("<crs>EPSG:4326</crs></bounds>");
            }
        }
        String body = "<layerGroup>" +
                "<name>" + groupName + "</name>" +
                "<title>" + title + "</title>" +
                "<mode>SINGLE</mode>" +
                layersXml +
                boundsXml +
                "</layerGroup>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            // 明确指定 charset=UTF-8 以避免中文标题乱码
            request.setHeader("Content-Type", "application/xml; charset=UTF-8");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();
                // GeoServer 创建成功返回 201，但部分版本在已存在等场景返回 200
                return statusCode == 201 || statusCode == 200;
            }
        } catch (Exception e) {
            log.error("Failed to create layer group", e);
        }
        return false;
    }

    /**
     * 执行 WPS 分析
     */
    public String executeWPSProcess(String processId, String inputsXml) {
        String url = config.getGeoServerUrl() + "/wps";
        String body = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<wps:Execute version=\"1.0.0\" service=\"WPS\"" +
                " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"" +
                " xmlns=\"http://www.opengis.net/wps/1.0.0\"" +
                " xmlns:wps=\"http://www.opengis.net/wps/1.0.0\"" +
                " xmlns:ows=\"http://www.opengis.net/ows/1.1\"" +
                " xmlns:gml=\"http://www.opengis.net/gml\"" +
                " xmlns:ogc=\"http://www.opengis.net/ogc\">" +
                "<ows:Identifier>" + processId + "</ows:Identifier>" +
                "<wps:DataInputs>" + inputsXml + "</wps:DataInputs>" +
                "<wps:ResponseForm>" +
                "<wps:RawDataOutput mimeType=\"application/json\">" +
                "<ows:Identifier>result</ows:Identifier>" +
                "</wps:RawDataOutput>" +
                "</wps:ResponseForm>" +
                "</wps:Execute>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "text/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                return EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
            }
        } catch (Exception e) {
            log.error("Failed to execute WPS process", e);
        }
        return null;
    }

    /**
     * 从 WFS 拉取图层全量要素（GeoJSON 格式），供 WPS 分析作为输入
     */
    public String getFeaturesGeoJson(String layerFullName) {
        // layerFullName 形如 workspace:layername
        String url = config.getGeoServerUrl() + "/wfs?service=WFS&version=1.0.0&request=GetFeature" +
                "&typeName=" + layerFullName + "&outputFormat=application/json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                if (response.getStatusLine().getStatusCode() == 200 && json != null && json.contains("\"features\"")) {
                    return json;
                }
                log.warn("WFS GetFeature 返回异常 status={} body={}",
                        response.getStatusLine().getStatusCode(),
                        json == null ? "" : json.substring(0, Math.min(200, json.length())));
            }
        } catch (Exception e) {
            log.error("Failed to get features geojson for {}", layerFullName, e);
        }
        return null;
    }

    /**
     * 执行 gs:BufferFeatureCollection 缓冲区分析（GeoJSON 输入/输出）
     * @param layerFullName 图层全名（workspace:layername）
     * @param distance      缓冲距离（图层坐标系单位；EPSG:4326 为度）
     * @return GeoJSON 结果字符串，失败返回 null
     */
    public String executeWPSBuffer(String layerFullName, double distance) {
        String featuresJson = getFeaturesGeoJson(layerFullName);
        if (featuresJson == null) {
            log.error("WPS buffer: 无法获取图层 {} 的要素数据", layerFullName);
            return null;
        }
        // CDATA 内不能再包含 "]]>"，GeoJSON 数据不会出现该序列
        String body = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<wps:Execute version=\"1.0.0\" service=\"WPS\"" +
                " xmlns:wps=\"http://www.opengis.net/wps/1.0.0\"" +
                " xmlns:ows=\"http://www.opengis.net/ows/1.1\">" +
                "<ows:Identifier>gs:BufferFeatureCollection</ows:Identifier>" +
                "<wps:DataInputs>" +
                "<wps:Input>" +
                "<ows:Identifier>features</ows:Identifier>" +
                "<wps:Data><wps:ComplexData mimeType=\"application/json\"><![CDATA[" + featuresJson + "]]></wps:ComplexData></wps:Data>" +
                "</wps:Input>" +
                "<wps:Input>" +
                "<ows:Identifier>distance</ows:Identifier>" +
                "<wps:Data><wps:LiteralData>" + distance + "</wps:LiteralData></wps:Data>" +
                "</wps:Input>" +
                "</wps:DataInputs>" +
                "<wps:ResponseForm>" +
                "<wps:RawDataOutput mimeType=\"application/json\">" +
                "<ows:Identifier>result</ows:Identifier>" +
                "</wps:RawDataOutput>" +
                "</wps:ResponseForm>" +
                "</wps:Execute>";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(config.getGeoServerUrl() + "/wps");
            request.setHeader("Content-Type", "text/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                String out = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                int status = response.getStatusLine().getStatusCode();
                if (status == 200 && out != null && out.contains("\"features\"")) {
                    return out;
                }
                log.error("WPS buffer 执行失败 status={} body={}",
                        status, out == null ? "" : out.substring(0, Math.min(300, out.length())));
            }
        } catch (Exception e) {
            log.error("Failed to execute WPS buffer for {}", layerFullName, e);
        }
        return null;
    }

    /**
     * 获取 GeoServer 版本信息
     */
    public JSONObject getServerVersion() {
        String url = config.getGeoServerUrl() + "/rest/about/version.json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                String json = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONObject obj = JSON.parseObject(json);
                return obj.getJSONObject("about");
            }
        } catch (Exception e) {
            log.error("Failed to get server version", e);
        }
        return null;
    }

    /**
     * 重新加载配置
     */
    public boolean reloadConfiguration() {
        String url = config.getGeoServerUrl() + "/rest/reload";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            request.setHeader("Content-Type", "application/xml");
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to reload configuration", e);
        }
        return false;
    }

    /**
     * 重置配置
     */
    public boolean resetConfiguration() {
        String url = config.getGeoServerUrl() + "/rest/reset";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(url);
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            log.error("Failed to reset configuration", e);
        }
        return false;
    }
}

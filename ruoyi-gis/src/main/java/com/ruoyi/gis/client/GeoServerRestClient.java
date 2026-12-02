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
     * 从 featureType/coverage 资源 href 中提取工作空间名称
     * href格式: http://host/geoserver/rest/workspaces/{workspace}/datastores/{store}/featuretypes/{name}.json
     */
    private String extractWorkspaceFromResourceHref(String href) {
        if (href == null || href.isEmpty()) {
            return null;
        }
        try {
            int wsIndex = href.indexOf("/workspaces/");
            if (wsIndex >= 0) {
                String afterWs = href.substring(wsIndex + "/workspaces/".length());
                int nextSlash = afterWs.indexOf('/');
                if (nextSlash > 0) {
                    return afterWs.substring(0, nextSlash);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to extract workspace from resource href: {}", href);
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
     * 发布分析结果为图层（GeoJSON -> GeoTools Properties 文件 -> featureType）
     * Properties 通道已在 demo 数据验证可行；GeoJSON data store 需扩展 jar 不可用。
     * 上传通道：PUT /rest/workspaces/{ws}/datastores/{store}/file.properties
     * （GeoServer 自动落盘到 store directory 并按 nativeName 识别）
     *
     * @param featuresJson WPS/分析输出的 GeoJSON FeatureCollection 字符串
     * @return 成功返回图层全名 workspace:layerName，失败返回 null
     */
    public String publishAnalysisLayer(String workspace, String storeName, String layerName, String title,
            String featuresJson, String srs) {
        try {
            JSONObject fc = JSON.parseObject(featuresJson);
            JSONArray features = fc.getJSONArray("features");
            if (features == null || features.isEmpty()) {
                log.warn("publishAnalysisLayer: 输入无要素");
                return null;
            }

            // 1) GeoJSON -> properties 行（几何转 WKT，属性 | 分隔，分隔符转义为全角）
            JSONObject first = features.getJSONObject(0);
            JSONObject firstProps = first.getJSONObject("properties");
            List<String> propNames = new ArrayList<>();
            if (firstProps != null) {
                for (String k : firstProps.keySet()) {
                    propNames.add(k);
                }
            }
            StringBuilder sb = new StringBuilder("_=");
            for (String p : propNames) {
                sb.append(p).append(":String,");
            }
            sb.append("geom:Geometry:srid=4326\n");

            for (int i = 0; i < features.size(); i++) {
                JSONObject feat = features.getJSONObject(i);
                JSONObject props = feat.getJSONObject("properties");
                JSONObject geom = feat.getJSONObject("geometry");
                String wkt = geoJsonToWkt(geom);
                if (wkt == null) {
                    continue;
                }
                sb.append("f").append(String.format("%03d", i + 1)).append('=');
                for (String p : propNames) {
                    Object v = props == null ? null : props.get(p);
                    String s = v == null ? "" : String.valueOf(v).replace("|", "｜").replace("=", "＝");
                    sb.append(s).append('|');
                }
                sb.append(wkt).append('\n');
            }
            String propsContent = sb.toString();

            // 2) 确保 analysis store 存在（Properties 类型，指向 data/analysis 目录）
            if (!existsDataStore(workspace, storeName)) {
                String createStoreBody = "{\"dataStore\":{\"name\":\"" + storeName
                        + "\",\"type\":\"Properties\",\"enabled\":true,"
                        + "\"connectionParameters\":{\"entry\":["
                        + "{\"@key\":\"directory\",\"$\":\"file:/opt/geoserver/data_dir/data/analysis\"},"
                        + "{\"@key\":\"charset\",\"$\":\"UTF-8\"}]}}}";
                try (CloseableHttpClient client = getHttpClient()) {
                    HttpPost req = new HttpPost(
                            config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores");
                    req.setHeader("Content-Type", "application/json");
                    req.setEntity(new StringEntity(createStoreBody, StandardCharsets.UTF_8));
                    try (CloseableHttpResponse resp = client.execute(req)) {
                        int code = resp.getStatusLine().getStatusCode();
                        log.info("Create analysis store {} status: {}", storeName, code);
                        if (code != 201 && code != 200) {
                            log.error("Create store failed: {}",
                                    EntityUtils.toString(resp.getEntity(), StandardCharsets.UTF_8));
                            return null;
                        }
                    }
                }
            }

            // 3) 通过 REST resource API 上传 properties 内容
            //    PUT /rest/resource/data/analysis/{layer}.properties（需目录已存在且属主正确）
            String uploadUrl = config.getGeoServerUrl() + "/rest/resource/data/analysis/"
                    + layerName + ".properties";
            try (CloseableHttpClient client = getHttpClient()) {
                HttpPut put = new HttpPut(uploadUrl);
                put.setHeader("Content-Type", "text/plain");
                put.setEntity(new StringEntity(propsContent, StandardCharsets.UTF_8));
                try (CloseableHttpResponse resp = client.execute(put)) {
                    int code = resp.getStatusLine().getStatusCode();
                    log.info("Upload properties via resource API status: {}", code);
                    if (code != 200 && code != 201) {
                        log.error("Resource upload failed: {}",
                                EntityUtils.toString(resp.getEntity(), StandardCharsets.UTF_8));
                        return null;
                    }
                }
            } catch (Exception e) {
                log.error("Resource upload failed", e);
                return null;
            }

            // 4) 显式发布 featureType（配置标题与真实边界；PUT file.properties 默认不带 bbox，
            //    REST 创建 featureType 也不会自动计算，缺失时 GeoServer 落库为 0,0,-1,-1 无效标记）
            double[] bbox = computeGeoJsonBbox(features);
            String ftUrl = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName
                    + "/featuretypes";
            String boundsXml = bbox != null
                    ? "<nativeBoundingBox><minx>" + bbox[0] + "</minx><miny>" + bbox[1]
                    + "</miny><maxx>" + bbox[2] + "</maxx><maxy>" + bbox[3]
                    + "</maxy><crs>EPSG:4326</crs></nativeBoundingBox>"
                    + "<latLonBoundingBox><minx>" + bbox[0] + "</minx><miny>" + bbox[1]
                    + "</miny><maxx>" + bbox[2] + "</maxx><maxy>" + bbox[3]
                    + "</maxy><crs>EPSG:4326</crs></latLonBoundingBox>"
                    : "";
            String ftBody = "<featureType><name>" + layerName + "</name><nativeName>" + layerName
                    + "</nativeName><title>" + title + "</title><srs>" + srs
                    + "</srs><enabled>true</enabled>" + boundsXml + "</featureType>";
            try (CloseableHttpClient client = getHttpClient()) {
                HttpPost post = new HttpPost(ftUrl);
                post.setHeader("Content-Type", "application/xml");
                post.setEntity(new StringEntity(ftBody, StandardCharsets.UTF_8));
                try (CloseableHttpResponse resp = client.execute(post)) {
                    int code = resp.getStatusLine().getStatusCode();
                    log.info("Publish analysis layer {} status: {}", layerName, code);
                    // 201=新建成功; 409/500=可能 PUT 时已自动创建，验证存在即可
                    if (code == 201) {
                        return workspace + ":" + layerName;
                    }
                }
            }
            // 5) 无论第4步结果，验证图层确实可用（PUT 可能已自动建好）
            if (existsFeatureType(workspace, storeName, layerName)) {
                // 图层已存在但可能是 PUT 自动创建（无标题/无 bbox），尝试补齐配置
                try {
                    String fixUrl = config.getGeoServerUrl() + "/rest/workspaces/" + workspace
                            + "/datastores/" + storeName + "/featuretypes/" + layerName;
                    HttpPut fix = new HttpPut(fixUrl);
                    fix.setHeader("Content-Type", "application/xml");
                    fix.setEntity(new StringEntity(ftBody, StandardCharsets.UTF_8));
                    try (CloseableHttpClient client = getHttpClient();
                         CloseableHttpResponse resp = client.execute(fix)) {
                        log.info("Fix analysis layer config {} status: {}", layerName,
                                resp.getStatusLine().getStatusCode());
                    }
                } catch (Exception ignore) {
                    // 补齐失败不影响已验证存在的图层
                }
                return workspace + ":" + layerName;
            }
            return null;
        } catch (Exception e) {
            log.error("publishAnalysisLayer 失败", e);
            return null;
        }
    }

    /** 从 GeoJSON FeatureCollection 数组计算 [minx, miny, maxx, maxy]，无有效坐标返回 null */
    private double[] computeGeoJsonBbox(JSONArray features) {
        double minx = Double.MAX_VALUE, miny = Double.MAX_VALUE, maxx = -Double.MAX_VALUE, maxy = -Double.MAX_VALUE;
        boolean any = false;
        for (int i = 0; i < features.size(); i++) {
            JSONObject geom = features.getJSONObject(i).getJSONObject("geometry");
            if (geom == null) {
                continue;
            }
            double[] b = bboxOfCoords(geom.get("coordinates"));
            if (b == null) {
                continue;
            }
            any = true;
            minx = Math.min(minx, b[0]);
            miny = Math.min(miny, b[1]);
            maxx = Math.max(maxx, b[2]);
            maxy = Math.max(maxy, b[3]);
        }
        return any ? new double[]{minx, miny, maxx, maxy} : null;
    }

    /** 递归扫描 GeoJSON coordinates 结构求 bbox */
    private double[] bboxOfCoords(Object node) {
        if (!(node instanceof JSONArray)) {
            return null;
        }
        JSONArray arr = (JSONArray) node;
        if (arr.isEmpty()) {
            return null;
        }
        Object first = arr.get(0);
        if (first instanceof Number) {
            if (arr.size() >= 2 && arr.get(1) instanceof Number) {
                double x = arr.getDouble(0), y = arr.getDouble(1);
                return new double[]{x, y, x, y};
            }
            return null;
        }
        double minx = Double.MAX_VALUE, miny = Double.MAX_VALUE, maxx = -Double.MAX_VALUE, maxy = -Double.MAX_VALUE;
        boolean any = false;
        for (Object child : arr) {
            double[] b = bboxOfCoords(child);
            if (b == null) {
                continue;
            }
            any = true;
            minx = Math.min(minx, b[0]);
            miny = Math.min(miny, b[1]);
            maxx = Math.max(maxx, b[2]);
            maxy = Math.max(maxy, b[3]);
        }
        return any ? new double[]{minx, miny, maxx, maxy} : null;
    }

    /** 判断 data store 是否存在 */
    private boolean existsDataStore(String workspace, String storeName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/"
                + storeName + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            return false;
        }
    }

    /** 判断 featureType 是否存在 */
    private boolean existsFeatureType(String workspace, String storeName, String layerName) {
        String url = config.getGeoServerUrl() + "/rest/workspaces/" + workspace + "/datastores/" + storeName
                + "/featuretypes/" + layerName + ".json";
        try (CloseableHttpClient client = getHttpClient()) {
            HttpGet request = new HttpGet(url);
            request.setHeader("Accept", "application/json");
            try (CloseableHttpResponse response = client.execute(request)) {
                return response.getStatusLine().getStatusCode() == 200;
            }
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * GeoJSON geometry 对象转 WKT（Point/LineString/Polygon 及 Multi 系全覆盖）
     */
    private String geoJsonToWkt(JSONObject geom) {
        if (geom == null) {
            return null;
        }
        String type = geom.getString("type");
        Object coords = geom.get("coordinates");
        if (type == null || coords == null) {
            return null;
        }
        String coordText = buildWktCoords(coords);
        if (coordText == null) {
            return null;
        }
        // 修正 Point：坐标对输出为 "x y"，POINT 直接拼接
        if ("Point".equals(type)) {
            return "POINT (" + coordText + ")";
        }
        switch (type) {
            case "LineString":      return "LINESTRING " + coordText;
            case "Polygon":         return "POLYGON " + coordText;
            case "MultiPoint":      return "MULTIPOINT " + coordText;
            case "MultiLineString": return "MULTILINESTRING " + coordText;
            case "MultiPolygon":    return "MULTIPOLYGON " + coordText;
            default: return null;
        }
    }

    /**
     * 递归构建 WKT 坐标串。
     * 坐标对（Number 数组）→ "x y"（不带括号）；
     * 数组层（环/子几何）→ "(child,child)"。
     * 注意：坐标对不能自带括号，否则会生成 ((x y), (x y)) 这类非法 WKT。
     */
    private String buildWktCoords(Object node) {
        if (!(node instanceof JSONArray)) {
            return null;
        }
        JSONArray arr = (JSONArray) node;
        if (arr.isEmpty()) {
            return null;
        }
        Object first = arr.get(0);
        if (first instanceof Number) {
            // 坐标对：输出 "x y"，由上层括号包裹
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < arr.size(); i++) {
                if (i > 0) {
                    sb.append(' ');
                }
                sb.append(trimNum(arr.getDouble(i)));
            }
            return sb.toString();
        }
        StringBuilder sb = new StringBuilder("(");
        boolean firstItem = true;
        for (Object child : arr) {
            String t = buildWktCoords(child);
            if (t == null) {
                continue;
            }
            if (!firstItem) {
                sb.append(", ");
            }
            sb.append(t);
            firstItem = false;
        }
        if (sb.length() <= 2) {
            return null;
        }
        return sb.append(')').toString();
    }

    /** 数字格式化：整数去小数点，浮点保留 7 位（消除 GeoJSON 浮点噪声） */
    private String trimNum(double d) {
        if (d == Math.floor(d) && !Double.isInfinite(d)) {
            return String.valueOf((long) d);
        }
        return String.valueOf(Math.round(d * 1e7) / 1e7);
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
                // 严格校验：纯 JSON 才算成功（防止异常拼接体误判，与 postWpsExecute 一致）
                if (status == 200 && out != null && out.trim().startsWith("{") && out.contains("\"features\"")) {
                    int braceEnd = out.lastIndexOf('}');
                    if (braceEnd < 0 || out.substring(braceEnd + 1).trim().isEmpty()) {
                        return out;
                    }
                    log.error("WPS buffer 返回异常拼接体（JSON 后附异常 XML）: {}",
                            out.substring(braceEnd + 1, Math.min(out.length(), braceEnd + 201)));
                } else {
                    log.error("WPS buffer 执行失败 status={} body={}",
                            status, out == null ? "" : out.substring(0, Math.min(300, out.length())));
                }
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

    // ==================== WPS 叠加/统计分析（实测验证通过的调用格式） ====================

    /**
     * 两图层相交分析（gs:IntersectionFeatureCollection，GeoJSON 输入/输出）。
     * 注意：第一个图层必须是线或面（进程要求 polygonal/linear），点图层应作为第二输入。
     *
     * @param layer1 全名 workspace:layer（需为线/面）
     * @param layer2 全名 workspace:layer
     * @return GeoJSON 结果，失败返回 null
     */
    public String executeWPSIntersection(String layer1, String layer2) {
        return executeWPSOverlay("gs:IntersectionFeatureCollection",
                "first feature collection", layer1, "second feature collection", layer2);
    }

    /**
     * 两图层联合分析（gs:UnionFeatureCollection，GeoJSON 输入/输出）。
     * 两图层默认几何类型必须一致，否则进程抛 "Different default geometries"。
     */
    public String executeWPSUnion(String layer1, String layer2) {
        return executeWPSOverlay("gs:UnionFeatureCollection", "first", layer1, "second", layer2);
    }

    /**
     * 通用叠加分析执行：WFS 拉取两图层 GeoJSON → CDATA 内嵌进 WPS 请求。
     * （WPS Reference/WFS-Body 方式在 GeoServer 2.22 有 ClassCastException 兼容问题，不可用）
     */
    private String executeWPSOverlay(String processId, String input1Name, String layer1,
            String input2Name, String layer2) {
        String f1 = getFeaturesGeoJson(layer1);
        String f2 = getFeaturesGeoJson(layer2);
        if (f1 == null) {
            log.error("WPS {}: 无法获取图层 {} 的要素数据", processId, layer1);
            return null;
        }
        if (f2 == null) {
            log.error("WPS {}: 无法获取图层 {} 的要素数据", processId, layer2);
            return null;
        }
        String body = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<wps:Execute version=\"1.0.0\" service=\"WPS\"" +
                " xmlns:wps=\"http://www.opengis.net/wps/1.0.0\"" +
                " xmlns:ows=\"http://www.opengis.net/ows/1.1\">" +
                "<ows:Identifier>" + processId + "</ows:Identifier>" +
                "<wps:DataInputs>" +
                "<wps:Input><ows:Identifier>" + input1Name + "</ows:Identifier>" +
                "<wps:Data><wps:ComplexData mimeType=\"application/json\"><![CDATA[" + f1 + "]]></wps:ComplexData></wps:Data>" +
                "</wps:Input>" +
                "<wps:Input><ows:Identifier>" + input2Name + "</ows:Identifier>" +
                "<wps:Data><wps:ComplexData mimeType=\"application/json\"><![CDATA[" + f2 + "]]></wps:ComplexData></wps:Data>" +
                "</wps:Input>" +
                "</wps:DataInputs>" +
                "<wps:ResponseForm>" +
                "<wps:RawDataOutput mimeType=\"application/json\"><ows:Identifier>result</ows:Identifier></wps:RawDataOutput>" +
                "</wps:ResponseForm>" +
                "</wps:Execute>";
        return postWpsExecute(body, processId);
    }

    /**
     * 栅格区域统计（gs:RasterZonalStatistics）。
     * 栅格输入用 WCS 2.0.1 KVP Reference（容器内部地址）拉取 GeoTIFF；
     * 矢量分区用 WFS GeoJSON CDATA 内嵌。分区图层必须是面要素。
     *
     * @param rasterLayer 栅格图层全名 workspace:layer
     * @param vectorLayer 矢量分区图层全名（需为面）
     * @return GeoJSON 统计结果（每个分区含 count/min/max/sum/avg），失败返回 null
     */
    public String executeWPSZonalStatistics(String rasterLayer, String vectorLayer) {
        String zones = getFeaturesGeoJson(vectorLayer);
        if (zones == null) {
            log.error("WPS zonal: 无法获取分区图层 {} 的要素数据", vectorLayer);
            return null;
        }
        // 栅格 coverageId 格式：workspace__layer（WCS 2.0.1 双下划线编码）
        String coverageId = rasterLayer.replace(":", "__");
        String baseUrl = config.getInternalGeoServerUrl();
        // Reference href 中的 & 必须转义为 &amp;，否则 WPS 解析失败
        String href = baseUrl + "/ows?service=WCS&amp;version=2.0.1&amp;request=GetCoverage"
                + "&amp;coverageId=" + coverageId + "&amp;format=image/tiff";
        String body = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>" +
                "<wps:Execute version=\"1.0.0\" service=\"WPS\"" +
                " xmlns:wps=\"http://www.opengis.net/wps/1.0.0\"" +
                " xmlns:ows=\"http://www.opengis.net/ows/1.1\"" +
                " xmlns:xlink=\"http://www.w3.org/1999/xlink\">" +
                "<ows:Identifier>gs:RasterZonalStatistics</ows:Identifier>" +
                "<wps:DataInputs>" +
                "<wps:Input><ows:Identifier>data</ows:Identifier>" +
                "<wps:Reference mimeType=\"image/tiff\" xlink:href=\"" + href + "\"/>" +
                "</wps:Input>" +
                "<wps:Input><ows:Identifier>zones</ows:Identifier>" +
                "<wps:Data><wps:ComplexData mimeType=\"application/json\"><![CDATA[" + zones + "]]></wps:ComplexData></wps:Data>" +
                "</wps:Input>" +
                "</wps:DataInputs>" +
                "<wps:ResponseForm>" +
                "<wps:RawDataOutput mimeType=\"application/json\"><ows:Identifier>statistics</ows:Identifier></wps:RawDataOutput>" +
                "</wps:ResponseForm>" +
                "</wps:Execute>";
        return postWpsExecute(body, "gs:RasterZonalStatistics");
    }

    /** 提交 WPS Execute 请求并校验返回 GeoJSON */
    private String postWpsExecute(String body, String processId) {
        try (CloseableHttpClient client = getHttpClient()) {
            HttpPost request = new HttpPost(config.getGeoServerUrl() + "/wps");
            request.setHeader("Content-Type", "text/xml");
            request.setEntity(new StringEntity(body, StandardCharsets.UTF_8));
            try (CloseableHttpResponse response = client.execute(request)) {
                String out = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                int status = response.getStatusLine().getStatusCode();
                // 严格校验：必须是纯 JSON（"{"开头）且含 features；GeoServer 出错时会拼接
                // "空 FeatureCollection + ExceptionReport XML"，单看 contains 会误判成功
                boolean jsonShape = status == 200 && out != null
                        && out.trim().startsWith("{") && out.contains("\"features\"");
                if (jsonShape) {
                    int braceEnd = out.lastIndexOf('}');
                    if (braceEnd < 0 || out.substring(braceEnd + 1).trim().isEmpty()) {
                        return out;
                    }
                    log.error("WPS {} 返回异常拼接体（JSON 后附异常 XML）: {}", processId,
                            out.substring(braceEnd + 1, Math.min(out.length(), braceEnd + 201)));
                } else {
                    log.error("WPS {} 执行失败 status={} body={}", processId, status,
                            out == null ? "" : out.substring(0, Math.min(300, out.length())));
                }
            }
        } catch (Exception e) {
            log.error("Failed to execute WPS {}", processId, e);
        }
        return null;
    }
}

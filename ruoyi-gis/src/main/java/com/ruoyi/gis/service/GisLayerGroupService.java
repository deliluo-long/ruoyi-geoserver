package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.client.GeoServerRestClient;
import com.ruoyi.gis.domain.GisLayerGroup;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GisLayerGroupService {

    @Autowired
    private GeoServerRestClient restClient;

    public List<GisLayerGroup> listLayerGroups(String workspaceName) {
        List<GisLayerGroup> result = new ArrayList<>();
        List<JSONObject> groups = restClient.getLayerGroups(workspaceName);
        if (groups != null) {
            for (JSONObject group : groups) {
                GisLayerGroup gisGroup = new GisLayerGroup();
                gisGroup.setName(group.getString("name"));
                gisGroup.setWorkspaceName(workspaceName);
                result.add(gisGroup);
            }
        }
        return result;
    }

    public GisLayerGroup getLayerGroup(String workspaceName, String groupName) {
        JSONObject group = restClient.getLayerGroupInfo(workspaceName, groupName);
        if (group != null) {
            GisLayerGroup gisGroup = new GisLayerGroup();
            gisGroup.setName(group.getString("name"));
            gisGroup.setTitle(group.getString("title"));
            gisGroup.setWorkspaceName(workspaceName);
            gisGroup.setMode(group.getString("mode"));
            return gisGroup;
        }
        return null;
    }

    public boolean deleteLayerGroup(String workspaceName, String groupName) {
        return restClient.deleteLayerGroup(workspaceName, groupName);
    }

    // ==================== 新增功能方法 ====================

    /**
     * 创建图层组
     */
    public boolean createLayerGroup(String workspace, String groupName, String title, List<String> layerNames, String bounds) {
        return restClient.createLayerGroup(workspace, groupName, title, layerNames, bounds);
    }
}

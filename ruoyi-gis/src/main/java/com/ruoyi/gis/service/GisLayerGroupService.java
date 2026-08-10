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
                String groupName = group.getString("name");
                GisLayerGroup gisGroup = new GisLayerGroup();
                gisGroup.setName(groupName);
                gisGroup.setWorkspaceName(workspaceName);
                // 列表API仅返回name和href，需查询详情获取title/mode/bounds
                JSONObject detail = restClient.getLayerGroupInfo(workspaceName, groupName);
                if (detail != null) {
                    gisGroup.setTitle(detail.getString("title"));
                    gisGroup.setMode(detail.getString("mode"));
                    // 组装边界范围字符串
                    JSONObject bbox = detail.getJSONObject("bounds");
                    if (bbox != null) {
                        String bounds = bbox.getDouble("minx") + "," + bbox.getDouble("miny") + ","
                                + bbox.getDouble("maxx") + "," + bbox.getDouble("maxy");
                        gisGroup.setBounds(bounds);
                    }
                }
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

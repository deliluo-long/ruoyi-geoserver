package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.client.GeoServerRestClient;
import com.ruoyi.gis.domain.GisWorkspace;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GisWorkspaceService {

    @Autowired
    private GeoServerRestClient restClient;

    public List<GisWorkspace> listWorkspaces() {
        List<GisWorkspace> result = new ArrayList<>();
        List<String> names = restClient.getWorkspaces();
        if (names != null) {
            for (String name : names) {
                GisWorkspace workspace = new GisWorkspace();
                workspace.setName(name);
                result.add(workspace);
            }
        }
        return result;
    }

    public boolean createWorkspace(String name, String uri) {
        return restClient.createWorkspace(name, uri);
    }

    public boolean deleteWorkspace(String name) {
        return restClient.deleteWorkspace(name);
    }

    public boolean existsWorkspace(String name) {
        return restClient.existsWorkspace(name);
    }
}

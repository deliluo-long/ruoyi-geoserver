package com.ruoyi.gis.service;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.gis.client.GeoServerRestClient;
import com.ruoyi.gis.domain.GisStyle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GisStyleService {

    @Autowired
    private GeoServerRestClient restClient;

    public List<GisStyle> listStyles() {
        List<GisStyle> result = new ArrayList<>();
        List<JSONObject> styles = restClient.getStyles();
        if (styles != null) {
            for (JSONObject style : styles) {
                GisStyle gisStyle = new GisStyle();
                gisStyle.setName(style.getString("name"));
                result.add(gisStyle);
            }
        }
        return result;
    }

    public String getStyleSld(String styleName) {
        return restClient.getStyleSld(styleName);
    }

    public boolean createStyle(String styleName, String sldContent) {
        return restClient.createStyle(styleName, sldContent);
    }

    public boolean updateStyle(String styleName, String sldContent) {
        return restClient.updateStyle(styleName, sldContent);
    }

    public boolean deleteStyle(String styleName) {
        return restClient.deleteStyle(styleName);
    }

    // ==================== 新增功能方法 ====================

    /**
     * 检查工作空间下的样式
     */
    public List<GisStyle> listStyles(String workspaceName) {
        List<GisStyle> result = new ArrayList<>();
        List<JSONObject> styles = restClient.getStyles();
        if (styles != null) {
            for (JSONObject style : styles) {
                GisStyle gisStyle = new GisStyle();
                gisStyle.setName(style.getString("name"));
                gisStyle.setWorkspaceName(workspaceName);
                result.add(gisStyle);
            }
        }
        return result;
    }
}

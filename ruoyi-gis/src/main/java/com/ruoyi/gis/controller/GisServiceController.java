package com.ruoyi.gis.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.gis.client.GeoServerRestClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gis/service")
public class GisServiceController extends BaseController {

    @Autowired
    private GeoServerRestClient restClient;

    @PreAuthorize("@ss.hasPermi('gis:service:list')")
    @GetMapping("/status")
    public AjaxResult status() {
        AjaxResult result = AjaxResult.success();
        result.put("connected", restClient.testConnection());
        result.put("geoserverUrl", restClient.getGeoServerUrl());
        return result;
    }

    @GetMapping("/wms/{workspace}/{layer}")
    public AjaxResult getWmsUrl(@PathVariable String workspace, @PathVariable String layer,
                                @RequestParam(required = false) String bbox,
                                @RequestParam(defaultValue = "800") int width,
                                @RequestParam(defaultValue = "600") int height) {
        String wmsUrl = restClient.getWmsPreviewUrl(workspace, layer, bbox, width, height);
        return success(wmsUrl);
    }

    @GetMapping("/wfs/{workspace}/{layer}")
    public AjaxResult getWfsUrl(@PathVariable String workspace, @PathVariable String layer,
                                @RequestParam(required = false, defaultValue = "application/json") String outputFormat) {
        String wfsUrl = restClient.getWfsUrl(workspace, layer, outputFormat);
        return success(wfsUrl);
    }

    @GetMapping("/capabilities/{service}")
    public AjaxResult getCapabilities(@PathVariable String service) {
        String capabilities = restClient.getCapabilities(service);
        return success(capabilities);
    }
}

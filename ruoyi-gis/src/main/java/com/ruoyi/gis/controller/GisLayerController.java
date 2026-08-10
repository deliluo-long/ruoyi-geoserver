package com.ruoyi.gis.controller;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.GisLayer;
import com.ruoyi.gis.service.GisLayerService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gis/layer")
public class GisLayerController extends BaseController {

    @Autowired
    private GisLayerService layerService;

    @PreAuthorize("@ss.hasPermi('gis:layer:list')")
    @GetMapping("/list")
    public TableDataInfo list(@RequestParam(required = false) String workspace) {
        List<GisLayer> list = layerService.listLayers(workspace);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:layer:query')")
    @GetMapping("/{workspace}/{name}")
    public AjaxResult getInfo(@PathVariable String workspace, @PathVariable String name) {
        return success(layerService.getLayerDetail(workspace, name));
    }

    @PreAuthorize("@ss.hasPermi('gis:layer:query')")
    @GetMapping("/bounds/{workspace}/{name}")
    public AjaxResult getBounds(@PathVariable String workspace, @PathVariable String name) {
        JSONObject bounds = layerService.getLayerBounds(workspace, name);
        return success(bounds);
    }

    @PreAuthorize("@ss.hasPermi('gis:layer:remove')")
    @DeleteMapping("/{workspace}/{name}")
    public AjaxResult remove(@PathVariable String workspace, @PathVariable String name) {
        boolean success = layerService.deleteLayer(workspace, name);
        return toAjax(success);
    }

    @GetMapping("/preview/{workspace}/{name}")
    public AjaxResult getPreviewUrl(@PathVariable String workspace, @PathVariable String name,
                                    @RequestParam(required = false) String bbox,
                                    @RequestParam(defaultValue = "800") int width,
                                    @RequestParam(defaultValue = "600") int height) {
        String url = layerService.getWmsPreviewUrl(workspace, name, bbox, width, height);
        return success(url);
    }

    @GetMapping("/wfs/{workspace}/{name}")
    public AjaxResult getWfsUrl(@PathVariable String workspace, @PathVariable String name) {
        String url = layerService.getWfsUrl(workspace, name);
        return success(url);
    }

    // ==================== 新增功能接口 ====================

    /**
     * 发布矢量图层
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:add')")
    @PostMapping("/publish/{workspace}/{storeName}/{layerName}")
    public AjaxResult publishFeatureLayer(@PathVariable String workspace,
                                          @PathVariable String storeName,
                                          @PathVariable String layerName,
                                          @RequestParam(required = false) String title,
                                          @RequestParam(defaultValue = "EPSG:4326") String srs) {
        boolean success = layerService.publishFeatureLayer(workspace, storeName, layerName, title, srs);
        return toAjax(success);
    }

    /**
     * 发布栅格图层
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:add')")
    @PostMapping("/publish-raster/{workspace}/{storeName}/{coverageName}")
    public AjaxResult publishRasterLayer(@PathVariable String workspace,
                                         @PathVariable String storeName,
                                         @PathVariable String coverageName,
                                         @RequestParam(required = false) String title,
                                         @RequestParam(defaultValue = "EPSG:4326") String srs) {
        boolean success = layerService.publishRasterLayer(workspace, storeName, coverageName, title, srs);
        return toAjax(success);
    }

    /**
     * 更新图层
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:edit')")
    @PutMapping("/{workspace}/{name}")
    public AjaxResult updateLayer(@PathVariable String workspace,
                                  @PathVariable String name,
                                  @RequestBody JSONObject params) {
        String title = params.getString("title");
        Boolean enabled = params.getBoolean("enabled");
        String defaultStyle = params.getString("defaultStyle");
        boolean success = layerService.updateLayer(workspace, name, title, enabled, defaultStyle);
        return toAjax(success);
    }

    /**
     * 删除图层（支持级联）
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:remove')")
    @DeleteMapping("/{workspace}/{name}/recurse")
    public AjaxResult removeWithRecurse(@PathVariable String workspace,
                                        @PathVariable String name,
                                        @RequestParam(defaultValue = "false") boolean recurse) {
        boolean success = layerService.deleteLayer(workspace, name, recurse);
        return toAjax(success);
    }

    /**
     * 获取要素类型详情
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:query')")
    @GetMapping("/featuretype/{workspace}/{storeName}/{featureTypeName}")
    public AjaxResult getFeatureTypeDetail(@PathVariable String workspace,
                                           @PathVariable String storeName,
                                           @PathVariable String featureTypeName) {
        return success(layerService.getFeatureTypeDetail(workspace, storeName, featureTypeName));
    }

    /**
     * 更新要素类型
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:edit')")
    @PutMapping("/featuretype/{workspace}/{storeName}/{featureTypeName}")
    public AjaxResult updateFeatureType(@PathVariable String workspace,
                                        @PathVariable String storeName,
                                        @PathVariable String featureTypeName,
                                        @RequestParam(required = false) String srs,
                                        @RequestParam(required = false) String nativeName) {
        boolean success = layerService.updateFeatureType(workspace, storeName, featureTypeName, srs, nativeName);
        return toAjax(success);
    }

    /**
     * 批量发布图层
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:add')")
    @PostMapping("/batch-publish/{workspace}/{storeName}")
    public AjaxResult batchPublishLayers(@PathVariable String workspace,
                                         @PathVariable String storeName,
                                         @RequestBody List<String> layerNames,
                                         @RequestParam(defaultValue = "EPSG:4326") String srs) {
        int successCount = layerService.batchPublishLayers(workspace, storeName, layerNames, srs);
        return success("成功发布 " + successCount + " 个图层");
    }

    /**
     * 批量删除图层
     */
    @PreAuthorize("@ss.hasPermi('gis:layer:remove')")
    @PostMapping("/batch-delete/{workspace}")
    public AjaxResult batchDeleteLayers(@PathVariable String workspace,
                                        @RequestBody List<String> layerNames,
                                        @RequestParam(defaultValue = "false") boolean recurse) {
        int successCount = layerService.batchDeleteLayers(workspace, layerNames, recurse);
        return success("成功删除 " + successCount + " 个图层");
    }
}

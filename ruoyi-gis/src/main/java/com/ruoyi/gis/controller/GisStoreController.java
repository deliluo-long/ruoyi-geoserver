package com.ruoyi.gis.controller;

import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.GisStore;
import com.ruoyi.gis.service.GisStoreService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gis/store")
public class GisStoreController extends BaseController {

    @Autowired
    private GisStoreService storeService;

    @PreAuthorize("@ss.hasPermi('gis:store:list')")
    @GetMapping("/datastores/{workspace}")
    public TableDataInfo listDataStores(@PathVariable String workspace) {
        List<GisStore> list = storeService.listDataStores(workspace);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:store:list')")
    @GetMapping("/coveragestores/{workspace}")
    public TableDataInfo listCoverageStores(@PathVariable String workspace) {
        List<GisStore> list = storeService.listCoverageStores(workspace);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:store:list')")
    @GetMapping("/all/{workspace}")
    public TableDataInfo listAllStores(@PathVariable String workspace) {
        List<GisStore> list = storeService.listAllStores(workspace);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:store:query')")
    @GetMapping("/datastore/{workspace}/{name}")
    public AjaxResult getDataStoreDetail(@PathVariable String workspace, @PathVariable String name) {
        return success(storeService.getDataStoreDetail(workspace, name));
    }

    @PreAuthorize("@ss.hasPermi('gis:store:add')")
    @PostMapping("/shapefile/{workspace}/{storeName}")
    public AjaxResult createShapefileStore(@PathVariable String workspace, 
                                           @PathVariable String storeName,
                                           @RequestBody String shapefilePath) {
        boolean success = storeService.createShapefileStore(workspace, storeName, shapefilePath);
        return toAjax(success);
    }

    @PreAuthorize("@ss.hasPermi('gis:store:add')")
    @PostMapping("/postgis/{workspace}/{storeName}")
    public AjaxResult createPostGISStore(@PathVariable String workspace,
                                         @PathVariable String storeName,
                                         @RequestBody JSONObject params) {
        boolean success = storeService.createPostGISStore(workspace, storeName, params);
        return toAjax(success);
    }

    @PreAuthorize("@ss.hasPermi('gis:store:remove')")
    @DeleteMapping("/datastore/{workspace}/{name}")
    public AjaxResult removeDataStore(@PathVariable String workspace, @PathVariable String name) {
        boolean success = storeService.deleteDataStore(workspace, name);
        return toAjax(success);
    }

    @PreAuthorize("@ss.hasPermi('gis:store:remove')")
    @DeleteMapping("/coveragestore/{workspace}/{name}")
    public AjaxResult removeCoverageStore(@PathVariable String workspace, @PathVariable String name) {
        boolean success = storeService.deleteCoverageStore(workspace, name);
        return toAjax(success);
    }

    // ==================== 新增功能接口 ====================

    /**
     * 创建 GeoTIFF 存储
     */
    @PreAuthorize("@ss.hasPermi('gis:store:add')")
    @PostMapping("/geotiff/{workspace}/{storeName}")
    public AjaxResult createGeoTiffStore(@PathVariable String workspace,
                                         @PathVariable String storeName,
                                         @RequestBody String geoTiffPath) {
        boolean success = storeService.createGeoTiffStore(workspace, storeName, geoTiffPath);
        return toAjax(success);
    }

    /**
     * 创建影像镶嵌存储
     */
    @PreAuthorize("@ss.hasPermi('gis:store:add')")
    @PostMapping("/imagemosaic/{workspace}/{storeName}")
    public AjaxResult createImageMosaicStore(@PathVariable String workspace,
                                             @PathVariable String storeName,
                                             @RequestBody String mosaicDir) {
        boolean success = storeService.createImageMosaicStore(workspace, storeName, mosaicDir);
        return toAjax(success);
    }

    /**
     * 发布 Coverage 图层
     */
    @PreAuthorize("@ss.hasPermi('gis:store:add')")
    @PostMapping("/coverage/{workspace}/{storeName}/{coverageName}")
    public AjaxResult publishCoverage(@PathVariable String workspace,
                                      @PathVariable String storeName,
                                      @PathVariable String coverageName,
                                      @RequestParam(required = false) String title,
                                      @RequestParam(defaultValue = "EPSG:4326") String srs) {
        boolean success = storeService.publishCoverage(workspace, storeName, coverageName, title, srs);
        return toAjax(success);
    }
}

package com.ruoyi.gis.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.GisLayerGroup;
import com.ruoyi.gis.service.GisLayerGroupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gis/layergroup")
public class GisLayerGroupController extends BaseController {

    @Autowired
    private GisLayerGroupService layerGroupService;

    @PreAuthorize("@ss.hasPermi('gis:layergroup:list')")
    @GetMapping("/list/{workspace}")
    public TableDataInfo list(@PathVariable String workspace) {
        List<GisLayerGroup> list = layerGroupService.listLayerGroups(workspace);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:layergroup:query')")
    @GetMapping("/{workspace}/{name}")
    public AjaxResult getInfo(@PathVariable String workspace, @PathVariable String name) {
        return success(layerGroupService.getLayerGroup(workspace, name));
    }

    @PreAuthorize("@ss.hasPermi('gis:layergroup:remove')")
    @DeleteMapping("/{workspace}/{name}")
    public AjaxResult remove(@PathVariable String workspace, @PathVariable String name) {
        boolean success = layerGroupService.deleteLayerGroup(workspace, name);
        return toAjax(success);
    }

    // ==================== 新增功能接口 ====================

    /**
     * 创建图层组
     */
    @PreAuthorize("@ss.hasPermi('gis:layergroup:add')")
    @PostMapping("/{workspace}")
    public AjaxResult create(@PathVariable String workspace,
                             @RequestParam String name,
                             @RequestParam(required = false) String title,
                             @RequestBody List<String> layerNames,
                             @RequestParam(required = false) String bounds) {
        boolean success = layerGroupService.createLayerGroup(workspace, name, title != null ? title : name, layerNames, bounds);
        return toAjax(success);
    }
}

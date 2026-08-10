package com.ruoyi.gis.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.GisWorkspace;
import com.ruoyi.gis.service.GisWorkspaceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gis/workspace")
public class GisWorkspaceController extends BaseController {

    @Autowired
    private GisWorkspaceService workspaceService;

    @PreAuthorize("@ss.hasPermi('gis:workspace:list')")
    @GetMapping("/list")
    public TableDataInfo list() {
        List<GisWorkspace> list = workspaceService.listWorkspaces();
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:workspace:add')")
    @PostMapping
    public AjaxResult add(@RequestBody GisWorkspace workspace) {
        if (workspaceService.existsWorkspace(workspace.getName())) {
            return error("工作空间已存在: " + workspace.getName());
        }
        boolean success = workspaceService.createWorkspace(workspace.getName(), workspace.getUri());
        return toAjax(success);
    }

    @PreAuthorize("@ss.hasPermi('gis:workspace:remove')")
    @DeleteMapping("/{name}")
    public AjaxResult remove(@PathVariable String name) {
        boolean success = workspaceService.deleteWorkspace(name);
        return toAjax(success);
    }

    @GetMapping("/exists/{name}")
    public AjaxResult exists(@PathVariable String name) {
        return success(workspaceService.existsWorkspace(name));
    }
}

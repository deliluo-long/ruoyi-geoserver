package com.ruoyi.gis.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.GisStyle;
import com.ruoyi.gis.service.GisStyleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gis/style")
public class GisStyleController extends BaseController {

    @Autowired
    private GisStyleService styleService;

    @PreAuthorize("@ss.hasPermi('gis:style:list')")
    @GetMapping("/list")
    public TableDataInfo list() {
        List<GisStyle> list = styleService.listStyles();
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:style:query')")
    @GetMapping("/sld/{name}")
    public AjaxResult getSld(@PathVariable String name) {
        String sld = styleService.getStyleSld(name);
        return success(sld);
    }

    @PreAuthorize("@ss.hasPermi('gis:style:add')")
    @PostMapping
    public AjaxResult add(@RequestBody GisStyle style) {
        boolean success = styleService.createStyle(style.getName(), style.getSldContent());
        return toAjax(success);
    }

    @PreAuthorize("@ss.hasPermi('gis:style:edit')")
    @PutMapping("/{name}")
    public AjaxResult edit(@PathVariable String name, @RequestBody GisStyle style) {
        boolean success = styleService.updateStyle(name, style.getSldContent());
        return toAjax(success);
    }

    @PreAuthorize("@ss.hasPermi('gis:style:remove')")
    @DeleteMapping("/{name}")
    public AjaxResult remove(@PathVariable String name) {
        boolean success = styleService.deleteStyle(name);
        return toAjax(success);
    }
}

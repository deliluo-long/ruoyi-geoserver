package com.ruoyi.gis.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.gis.domain.GisAnalysisTask;
import com.ruoyi.gis.service.GisAnalysisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/gis/analysis")
public class GisAnalysisController extends BaseController {

    @Autowired
    private GisAnalysisService analysisService;

    @PreAuthorize("@ss.hasPermi('gis:analysis:list')")
    @GetMapping("/list")
    public TableDataInfo list() {
        List<GisAnalysisTask> list = analysisService.listTasks();
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('gis:analysis:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(analysisService.getTask(id));
    }

    @PreAuthorize("@ss.hasPermi('gis:analysis:add')")
    @PostMapping
    public AjaxResult add(@RequestBody GisAnalysisTask task) {
        return toAjax(analysisService.createTask(task));
    }

    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/execute/{id}")
    public AjaxResult execute(@PathVariable Long id) {
        return toAjax(analysisService.executeTask(id));
    }

    @PreAuthorize("@ss.hasPermi('gis:analysis:remove')")
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable Long id) {
        return toAjax(analysisService.deleteTask(id));
    }

    // ==================== WPS 分析功能接口 ====================

    /**
     * 执行 WPS 分析
     */
    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/wps/{processId}")
    public AjaxResult executeWPS(@PathVariable String processId,
                                 @RequestBody String inputsJson) {
        String result = analysisService.executeWPSAnalysis(processId, inputsJson);
        return success(result);
    }

    /**
     * 缓冲区分析
     */
    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/buffer")
    public AjaxResult buffer(@RequestParam String layerName,
                             @RequestParam double distance,
                             @RequestParam(required = false, defaultValue = "meters") String unit) {
        String result = analysisService.buffer(layerName, distance, unit);
        return success(result);
    }

    /**
     * 相交分析
     */
    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/intersection")
    public AjaxResult intersection(@RequestParam String layer1,
                                   @RequestParam String layer2) {
        String result = analysisService.intersection(layer1, layer2);
        return success(result);
    }

    /**
     * 并集分析
     */
    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/union")
    public AjaxResult union(@RequestParam String layer1,
                            @RequestParam String layer2) {
        String result = analysisService.union(layer1, layer2);
        return success(result);
    }

    /**
     * 差异分析
     */
    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/difference")
    public AjaxResult difference(@RequestParam String layer1,
                                 @RequestParam String layer2) {
        String result = analysisService.difference(layer1, layer2);
        return success(result);
    }

    /**
     * 区域统计分析
     */
    @PreAuthorize("@ss.hasPermi('gis:analysis:execute')")
    @PostMapping("/zonal-stats")
    public AjaxResult zonalStatistics(@RequestParam String rasterLayer,
                                      @RequestParam String vectorLayer,
                                      @RequestParam String attribute) {
        String result = analysisService.zonalStatistics(rasterLayer, vectorLayer, attribute);
        return success(result);
    }
}

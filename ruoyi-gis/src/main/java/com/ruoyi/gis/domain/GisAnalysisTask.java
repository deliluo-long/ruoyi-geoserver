package com.ruoyi.gis.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GisAnalysisTask extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String type;
    private String inputLayer;
    private String outputLayer;
    private String analysisParams;
    private String status;
    private String result;
    private String endTime;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getInputLayer() {
        return inputLayer;
    }

    public void setInputLayer(String inputLayer) {
        this.inputLayer = inputLayer;
    }

    public String getOutputLayer() {
        return outputLayer;
    }

    public void setOutputLayer(String outputLayer) {
        this.outputLayer = outputLayer;
    }

    public String getAnalysisParams() {
        return analysisParams;
    }

    public void setAnalysisParams(String analysisParams) {
        this.analysisParams = analysisParams;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }
}

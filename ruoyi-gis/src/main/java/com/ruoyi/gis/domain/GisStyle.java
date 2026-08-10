package com.ruoyi.gis.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GisStyle extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String workspaceName;
    private String format;
    private String sldContent;
    private String description;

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

    public String getWorkspaceName() {
        return workspaceName;
    }

    public void setWorkspaceName(String workspaceName) {
        this.workspaceName = workspaceName;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public String getSldContent() {
        return sldContent;
    }

    public void setSldContent(String sldContent) {
        this.sldContent = sldContent;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

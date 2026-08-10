package com.ruoyi.gis.domain;

import com.ruoyi.common.core.domain.BaseEntity;

public class GisWorkspace extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String name;
    private String uri;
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

    public String getUri() {
        return uri;
    }

    public void setUri(String uri) {
        this.uri = uri;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}

package com.ruoyi.gis.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeoServerConfig {
    
    @Value("${geoserver.url:http://localhost:8081/geoserver}")
    private String geoServerUrl;

    @Value("${geoserver.username:admin}")
    private String username;

    @Value("${geoserver.password:geoserver}")
    private String password;

    public String getGeoServerUrl() {
        return geoServerUrl;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}

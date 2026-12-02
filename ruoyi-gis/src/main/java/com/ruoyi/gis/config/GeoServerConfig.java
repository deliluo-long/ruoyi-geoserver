package com.ruoyi.gis.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeoServerConfig {
    
    @Value("${geoserver.url:http://localhost:8081/geoserver}")
    private String geoServerUrl;

    /**
     * GeoServer 内部访问地址（WPS Reference 输入用）。
     * GeoServer 运行在 Docker 中时，WPS 进程在容器内回访自身服务（WCS 等），
     * 宿主机地址 localhost:8081 在容器内不可达，需要容器内视角的地址。
     * 未配置时回退到 geoserver.url。
     */
    @Value("${geoserver.internal-url:}")
    private String geoServerInternalUrl;

    @Value("${geoserver.username:admin}")
    private String username;

    @Value("${geoserver.password:geoserver}")
    private String password;

    public String getGeoServerUrl() {
        return geoServerUrl;
    }

    public String getInternalGeoServerUrl() {
        return (geoServerInternalUrl == null || geoServerInternalUrl.trim().isEmpty())
                ? geoServerUrl : geoServerInternalUrl.trim();
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}

package com.nsms.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nsms.cors")
public class CorsProperties {
    private String origins = "http://localhost:5173";

    public String getOrigins() { return origins; }
    public void setOrigins(String origins) { this.origins = origins; }
}

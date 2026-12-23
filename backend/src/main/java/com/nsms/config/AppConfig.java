package com.nsms.config;

import com.nsms.security.AdminProperties;
import com.nsms.security.JwtProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, AdminProperties.class, CorsProperties.class})
public class AppConfig {
}

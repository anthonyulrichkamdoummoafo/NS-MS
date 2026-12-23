package com.nsms.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping(value = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, String> apiRoot() {
        return Map.of(
                "service", "nsms-api",
                "health", "/actuator/health",
                "login", "POST /api/auth/login",
                "ui", "/"
        );
    }
}

package com.nsms.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the React SPA for client-side routes when the UI is bundled into the JAR.
 * Do not forward "/" or "/index.html" here — that causes an infinite forward loop.
 */
@Controller
public class SpaForwardController {

    @GetMapping(value = {
            "/login",
            "/privacy",
            "/terms",
            "/reports",
            "/years",
            "/years/**",
            "/classes",
            "/classes/**",
            "/subjects",
            "/students",
            "/students/**",
            "/parents",
            "/teachers",
            "/accounting",
            "/import",
            "/profile"
    })
    public String forward() {
        return "forward:/index.html";
    }
}

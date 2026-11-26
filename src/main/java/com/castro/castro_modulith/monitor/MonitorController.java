package com.castro.castro_modulith.monitor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MonitorController {

    private final String viteDevServerUrl;

    MonitorController(@Value("${app.vite.dev-server-url:}") String viteDevServerUrl) {
        this.viteDevServerUrl = viteDevServerUrl;
    }

    @GetMapping("/monitor")
    String index(Model model) {
        model.addAttribute("viteDevServerUrl", viteDevServerUrl);
        return "monitor/templates/monitor_index";
    }

}

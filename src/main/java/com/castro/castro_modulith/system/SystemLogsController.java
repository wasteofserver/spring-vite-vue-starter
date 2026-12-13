package com.castro.castro_modulith.system;

import com.castro.castro_modulith.common.Crumb;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;

@Controller
@RequestMapping("/system/logs")
public class SystemLogsController {
    private final RecentLogService logs;

    public SystemLogsController(RecentLogService logs) {
        this.logs = logs;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("crumbs", new Crumb[] {new Crumb("Settings", "/settings"), new Crumb("Logs", "/system/logs")});
        return "system/templates/logs";
    }

    @GetMapping(value = "/content", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> content() throws IOException {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(new MediaType("text", "plain", java.nio.charset.StandardCharsets.UTF_8))
                .body(logs.recentLogs());
    }
}
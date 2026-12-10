package com.castro.castro_modulith.monitor;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MonitorController {

    MonitorController() {
    }

    @GetMapping("/monitor")
    String index() {
        return "monitor/templates/monitor_index";
    }

}

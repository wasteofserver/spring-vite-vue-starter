package com.castro.castro_modulith.monitor;

import com.castro.castro_modulith.common.Crumb;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MonitorController {

    MonitorController() {
    }

    @GetMapping("/monitor")
    String index(Model model) {
        Crumb[] crumbs = new Crumb[] {
                new Crumb("Monitor", "/monitor"),
        };
        model.addAttribute("crumbs", crumbs);

        return "monitor/templates/monitor_index";
    }

}

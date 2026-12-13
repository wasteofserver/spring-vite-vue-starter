package com.castro.castro_modulith.settings;

import com.castro.castro_modulith.common.Crumb;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/settings")
public class SettingsController {

    @GetMapping
    public String settings(Model model) {
        model.addAttribute("crumbs", new Crumb[] {new Crumb("Settings", "/settings")});
        return "settings/templates/settings_index";
    }
}
package com.castro.castro_modulith.system;

import com.castro.castro_modulith.common.Crumb;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/system/reboot")
public class SystemRebootController {
    private final SystemInformationService information;
    private final SystemRestartService restart;

    public SystemRebootController(SystemInformationService information, SystemRestartService restart) {
        this.information = information;
        this.restart = restart;
    }

    @GetMapping
    public String index(Model model) {
        model.addAttribute("crumbs", new Crumb[] {new Crumb("Settings", "/settings"), new Crumb("Reboot", "/system/reboot")});
        model.addAttribute("info", information.information());
        return "system/templates/reboot";
    }

    @PostMapping
    public ResponseEntity<String> reboot() {
        if (!restart.restart()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).cacheControl(CacheControl.noStore()).body("Reboot already in progress.");
        }
        return ResponseEntity.accepted().cacheControl(CacheControl.noStore()).body("Reboot requested. Please wait, then reload this page.");
    }
}
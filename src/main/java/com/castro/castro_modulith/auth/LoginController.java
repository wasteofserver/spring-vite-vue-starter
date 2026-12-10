package com.castro.castro_modulith.auth;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    private final SetupStateService setupStateService;

    LoginController(SetupStateService setupStateService) {
        this.setupStateService = setupStateService;
    }

    @GetMapping("/login")
    public String login() {
        if (!setupStateService.isSetupComplete()) {
            return "redirect:/setup";
        }

        return "auth/templates/login";
    }

}

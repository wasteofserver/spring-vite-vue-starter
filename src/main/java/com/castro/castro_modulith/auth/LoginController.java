package com.castro.castro_modulith.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    private final String viteDevServerUrl;

    LoginController(@Value("${app.vite.dev-server-url:}") String viteDevServerUrl) {
        this.viteDevServerUrl = viteDevServerUrl;
    }

    @GetMapping("/login")
    public String login(Model model) {
        model.addAttribute("viteDevServerUrl", viteDevServerUrl);
        return "auth/templates/login";
    }

}

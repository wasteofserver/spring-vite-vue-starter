package com.castro.castro_modulith.hello;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class HelloController {

    private final String viteDevServerUrl;

    HelloController(@Value("${app.vite.dev-server-url:}") String viteDevServerUrl) {
        this.viteDevServerUrl = viteDevServerUrl;
    }

    @GetMapping("/")
    String index(Model model) {
        model.addAttribute("viteDevServerUrl", viteDevServerUrl);
        return "hello/templates/hello_index";
    }

}

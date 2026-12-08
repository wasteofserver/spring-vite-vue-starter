package com.castro.castro_modulith.config;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class ViteModelAdvice {

    private final ViteManifest viteManifest;

    public ViteModelAdvice(ViteManifest viteManifest) {
        this.viteManifest = viteManifest;
    }

    @ModelAttribute("vite")
    public ViteManifest viteManifest() {
        return viteManifest;
    }

    @ModelAttribute("pageGenerationTimer")
    public PageGenerationTimer pageGenerationTimer() {
        return new PageGenerationTimer();
    }

}

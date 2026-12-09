package com.castro.castro_modulith.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Optional;

@ControllerAdvice
public class ViteModelAdvice {

    private final ViteManifest viteManifest;
    private final ObjectProvider<BuildProperties> buildProperties;

    public ViteModelAdvice(ViteManifest viteManifest, ObjectProvider<BuildProperties> buildProperties) {
        this.viteManifest = viteManifest;
        this.buildProperties = buildProperties;
    }

    @ModelAttribute("vite")
    public ViteManifest viteManifest() {
        return viteManifest;
    }

    @ModelAttribute("pageGenerationTimer")
    public PageGenerationTimer pageGenerationTimer() {
        return new PageGenerationTimer();
    }

    @ModelAttribute("appVersion")
    public String appVersion() {
        return Optional.ofNullable(buildProperties.getIfAvailable())
                .map(BuildProperties::getVersion)
                .orElse("unknown");
    }

}

package com.castro.castro_modulith.config;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.info.BuildProperties;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Optional;

@ControllerAdvice
public class ViteModelAdvice {

    private final ViteManifest viteManifest;
    private final ObjectProvider<BuildProperties> buildProperties;
    private final String viteDevServerUrl;

    public ViteModelAdvice(
            ViteManifest viteManifest,
            ObjectProvider<BuildProperties> buildProperties,
            @Value("${app.vite.dev-server-url:}") String viteDevServerUrl
    ) {
        this.viteManifest = viteManifest;
        this.buildProperties = buildProperties;
        this.viteDevServerUrl = viteDevServerUrl;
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

    @ModelAttribute("viteDevServerUrl")
    public String viteDevServerUrl() {
        return viteDevServerUrl;
    }

}

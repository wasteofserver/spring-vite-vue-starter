package com.castro.castro_modulith.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;


@Component("vite")
public class ViteManifest {

    private final ResourceLoader resourceLoader;
    private final ObjectMapper objectMapper;
    private final String manifestLocation;
    private JsonNode root;

    public ViteManifest(
            ResourceLoader resourceLoader,
            ObjectMapper objectMapper,
            @Value("${app.vite.manifest:classpath:/static/.vite/manifest.json}") String manifestLocation) {
        this.resourceLoader = resourceLoader;
        this.objectMapper = objectMapper;
        this.manifestLocation = manifestLocation;

    }

    @PostConstruct
    void init() throws IOException {
        Resource resource = resourceLoader.getResource(manifestLocation);
        try (InputStream is = resource.getInputStream()) {
            this.root = objectMapper.readTree(is);
        } catch (IOException e) {
            e.printStackTrace();
            System.err.println("You probably need to generate resources: 'bun.exe run build'");
            System.exit(-1);
        }
    }

    public String script(String entryKey) {
        JsonNode entry = requireEntry(entryKey);
        return "/vite/" + entry.path("file").asString();
    }

    public List<String> css(String entryKey) {
        JsonNode entry = requireEntry(entryKey);
        List<String> files = new ArrayList<>();
        for (JsonNode cssNode : entry.path("css")) {
            files.add("/vite/" + cssNode.asString());
        }
        return files;
    }

    public List<String> imports(String entryKey) {
        JsonNode entry = requireEntry(entryKey);
        List<String> files = new ArrayList<>();
        for (JsonNode importKey : entry.path("imports")) {
            JsonNode importedChunk = root.path(importKey.asString());
            if (!importedChunk.isMissingNode()) {
                files.add("/vite/" + importedChunk.path("file").asString());
            }
        }
        return files;
    }

    private JsonNode requireEntry(String entryKey) {
        if (root == null || root.path(entryKey).isMissingNode()) {
            throw new IllegalStateException("Vite manifest entry not found: " + entryKey);
        }
        return root.path(entryKey);
    }

}

package com.castro.castro_modulith;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class ViteDevelopmentAssetsTests {

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void configureViteDevServerUrl(DynamicPropertyRegistry registry) {
        registry.add("app.vite.dev-server-url", () -> "http://127.0.0.1:5173");
    }

    @Test
    void rendersSharedSpringAssetsAndModuleAssetsFromVite() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("hello/templates/hello_index"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/@vite/client")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/hello/frontend/hello.js")))
                .andExpect(content().string(containsString("/css/global.css")))
                .andExpect(content().string(containsString("/js/global.js")));

        mockMvc.perform(get("/monitor"))
                .andExpect(status().isOk())
                .andExpect(view().name("monitor/templates/monitor_index"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/@vite/client")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/monitor/frontend/monitor.js")))
                .andExpect(content().string(containsString("/css/global.css")))
                .andExpect(content().string(containsString("/js/global.js")));

        mockMvc.perform(get("/css/global.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/js/global.js"))
                .andExpect(status().isOk());
    }
}

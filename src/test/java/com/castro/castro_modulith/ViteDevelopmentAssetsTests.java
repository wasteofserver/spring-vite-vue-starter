package com.castro.castro_modulith;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
    @WithMockUser(username = "test-user", roles = "USER")
    void rendersSharedSpringAssetsAndModuleAssetsFromVite() throws Exception {
        mockMvc.perform(get("/").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("hello/templates/hello_index"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/@vite/client")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/resources/js/global.js")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/hello/frontend/hello.js")));

        mockMvc.perform(get("/monitor").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("monitor/templates/monitor_index"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/@vite/client")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/resources/js/global.js")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/monitor/frontend/monitor.js")));

        mockMvc.perform(get("/css/global.css").with(user("test-user").roles("USER")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/js/global.js").with(user("test-user").roles("USER")))
                .andExpect(status().isOk());
    }
}

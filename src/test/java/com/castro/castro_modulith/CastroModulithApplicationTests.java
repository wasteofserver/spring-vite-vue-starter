package com.castro.castro_modulith;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.modulith.core.ApplicationModules;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
class CastroModulithApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rendersHelloWorldAndServesBuiltFrontendAssets() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("hello/templates/hello_index"))
                .andExpect(content().string(containsString("Hello, world!")))
                .andExpect(content().string(containsString("/vite/assets/global.css")))
                .andExpect(content().string(containsString("/vite/assets/global.js")))
                .andExpect(content().string(containsString("/vite/assets/hello.css")))
                .andExpect(content().string(containsString("/vite/assets/hello.js")));

        mockMvc.perform(get("/monitor"))
                .andExpect(status().isOk())
                .andExpect(view().name("monitor/templates/monitor_index"))
                .andExpect(content().string(containsString("Monitor Page")))
                .andExpect(content().string(containsString("/vite/assets/global.css")))
                .andExpect(content().string(containsString("/vite/assets/global.js")))
                .andExpect(content().string(containsString("/vite/assets/monitor.css")))
                .andExpect(content().string(containsString("/vite/assets/monitor.js")));

        mockMvc.perform(get("/vite/assets/global.css"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("font-family")));

        mockMvc.perform(get("/vite/assets/global.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("js-enabled")));

        mockMvc.perform(get("/vite/assets/hello.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/vite/assets/hello.js"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/vite/assets/monitor.css"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/vite/assets/monitor.js"))
                .andExpect(status().isOk());
    }

    @Test
    void verifiesModuleBoundaries() {
        ApplicationModules.of(CastroModulithApplication.class).verify();
    }

}

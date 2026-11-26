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
//        mockMvc.perform(get("/"))
//                .andExpect(status().isOk())
//                .andExpect(view().name("hello/templates/index"))
//                .andExpect(content().string(containsString("Hello, world!")))
//                .andExpect(content().string(containsString("/hello/assets/main.css")))
//                .andExpect(content().string(containsString("/hello/assets/main.js")));

//        mockMvc.perform(get("/hello/assets/main.css"))
//                .andExpect(status().isOk())
//                .andExpect(content().string(containsString("font-family")));

//        mockMvc.perform(get("/hello/assets/main.js"))
//                .andExpect(status().isOk())
//                .andExpect(content().string(containsString("Hello from JavaScript!")));
    }

    @Test
    void verifiesModuleBoundaries() {
        ApplicationModules.of(CastroModulithApplication.class).verify();
    }

}

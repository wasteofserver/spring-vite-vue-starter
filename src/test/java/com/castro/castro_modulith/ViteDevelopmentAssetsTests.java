package com.castro.castro_modulith;

import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ViteDevelopmentAssetsTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @DynamicPropertySource
    static void configureViteDevServerUrl(DynamicPropertyRegistry registry) {
        registry.add("app.vite.dev-server-url", () -> "http://127.0.0.1:5173");
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:file:vite-development-assets-tests?mode=memory&cache=shared");
    }

    @BeforeEach
    void ensureMockUserExists() {
        if (userRepository.existsByUsername("test-user")) {
            return;
        }
        CastroUser user = new CastroUser();
        user.setUsername("test-user");
        user.setEmail("test-user@example.com");
        user.setName("Test User");
        user.setPasswordHash(passwordEncoder.encode("password"));
        user.setRole("USER");
        userRepository.save(user);
    }

    @Test
    @WithMockUser(username = "test-user", roles = "USER")
    void rendersSharedSpringAssetsAndModuleAssetsFromVite() throws Exception {
        mockMvc.perform(get("/").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("hello/templates/hello_index"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/@vite/client")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/common/js/global.js")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/hello/frontend/hello.js")));

        mockMvc.perform(get("/monitor").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(view().name("monitor/templates/monitor_index"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/@vite/client")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/common/js/global.js")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/monitor/frontend/monitor.js")));

        mockMvc.perform(get("/settings/users").with(user("test-user").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("users/templates/system_preferences_users"))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/users/css/users.css")))
                .andExpect(content().string(containsString("http://127.0.0.1:5173/users/js/users.js")));

    }
}

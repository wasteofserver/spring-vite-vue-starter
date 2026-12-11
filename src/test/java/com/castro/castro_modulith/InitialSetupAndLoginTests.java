package com.castro.castro_modulith;

import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:file:initial-setup-tests?mode=memory&cache=shared")
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class InitialSetupAndLoginTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void resetUsers() {
        userRepository.deleteAll();
    }

    @Test
    void createsTheFirstAdministratorAndPreventsRepeatedSetup() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(redirectedUrl("/setup"));
        mockMvc.perform(get("/setup"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/setup").with(csrf())
                        .param("username", "admin")
                        .param("email", "admin@example.com")
                        .param("name", "Administrator")
                        .param("password", "strong-password"))
                .andExpect(redirectedUrl("/login?created"));

        CastroUser admin = userRepository.findByUsername("admin").orElseThrow();
        assertEquals("admin@example.com", admin.getEmail());
        assertEquals("Administrator", admin.getName());
        assertEquals("ADMIN", admin.getRole());
        assertTrue(admin.isEnabled());
        assertTrue(passwordEncoder.matches("strong-password", admin.getPasswordHash()));
        assertNotEquals("strong-password", admin.getPasswordHash());

        mockMvc.perform(post("/setup").with(csrf())
                        .param("username", "other-admin")
                        .param("email", "other@example.com")
                        .param("name", "Other Administrator")
                        .param("password", "strong-password"))
                .andExpect(status().is3xxRedirection());
        assertEquals(1, userRepository.count());
    }

    @Test
    void rejectsInvalidInitialSetup() throws Exception {
        mockMvc.perform(post("/setup").with(csrf())
                        .param("username", "a")
                        .param("email", "not-an-email")
                        .param("name", "Administrator")
                        .param("password", "strong-password"))
                .andExpect(redirectedUrl("/setup"));

        assertEquals(0, userRepository.count());
    }

    @Test
    void authenticatesByEmailUsingTheCanonicalUsername() throws Exception {
        CastroUser admin = new CastroUser();
        admin.setUsername("admin");
        admin.setEmail("admin@example.com");
        admin.setName("Administrator");
        admin.setPasswordHash(passwordEncoder.encode("strong-password"));
        admin.setRole("ADMIN");
        userRepository.save(admin);

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "admin@example.com")
                        .param("password", "wrong-password"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());

        mockMvc.perform(post("/login").with(csrf())
                        .param("username", "admin@example.com")
                        .param("password", "strong-password"))
                .andExpect(redirectedUrl("/"))
                .andExpect(authenticated().withUsername("admin"));
    }
}
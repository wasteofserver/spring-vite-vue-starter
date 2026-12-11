package com.castro.castro_modulith;

import com.castro.castro_modulith.users.UserAdministrationService;
import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:file:user-administration-tests?mode=memory&cache=shared")
@AutoConfigureMockMvc
class UserAdministrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UserAdministrationService userAdministrationService;

    @BeforeEach
    void resetUsers() {
        userRepository.deleteAll();
        userRepository.save(createUser("admin", "admin@example.com", "ADMIN"));
        userRepository.save(createUser("trader", "trader@example.com", "USER"));
    }

    @Test
    void rendersTheUsersPageForAdministrators() throws Exception {
        mockMvc.perform(get("/system-preferences").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("system/templates/system_preferences_users"))
                .andExpect(content().string(containsString("System preferences")))
                .andExpect(content().string(containsString("Users")))
                .andExpect(content().string(containsString("admin@example.com")))
                .andExpect(content().string(containsString("trader@example.com")));
    }

    @Test
    void restrictsTheUsersPageToAdministrators() throws Exception {
        mockMvc.perform(get("/system-preferences").with(user("trader").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyShowsSystemPreferencesInTheAccountMenuForAdministrators() throws Exception {
        mockMvc.perform(get("/").with(user("trader").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("System preferences"))));

        mockMvc.perform(get("/").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("System preferences")));
    }

    @Test
    void createsUsersWithAnEncodedPassword() throws Exception {
        mockMvc.perform(post("/system-preferences")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf())
                        .param("name", "New Trader")
                        .param("username", "new-trader")
                        .param("email", "new-trader@example.com")
                        .param("password", "strong-password")
                        .param("role", "USER"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/system-preferences"));

        CastroUser created = userRepository.findByUsername("new-trader").orElseThrow();
        assertEquals("New Trader", created.getName());
        assertEquals("USER", created.getRole());
        assertTrue(created.isEnabled());
        assertTrue(passwordEncoder.matches("strong-password", created.getPasswordHash()));
        assertNotEquals("strong-password", created.getPasswordHash());
    }

    @Test
    void disablesUsersWithoutDeletingTheirAccounts() throws Exception {
        CastroUser trader = userRepository.findByUsername("trader").orElseThrow();

        mockMvc.perform(post("/system-preferences/users/{id}/disable", trader.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/system-preferences"))
                .andExpect(flash().attribute("successMessage", "User 'trader' disabled."));

        CastroUser disabled = userRepository.findById(trader.getId()).orElseThrow();
        assertFalse(disabled.isEnabled());
    }

    @Test
    void enablesUsersAndReportsTheAffectedUsername() throws Exception {
        CastroUser trader = userRepository.findByUsername("trader").orElseThrow();
        trader.setEnabled(false);
        userRepository.saveAndFlush(trader);

        mockMvc.perform(post("/system-preferences/users/{id}/enable", trader.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/system-preferences"))
                .andExpect(flash().attribute("successMessage", "User 'trader' enabled."));

        assertTrue(userRepository.findById(trader.getId()).orElseThrow().isEnabled());
    }


    @Test
    void doesNotAllowDisablingTheLastEnabledAdministrator() {
        CastroUser admin = userRepository.findByUsername("admin").orElseThrow();

        assertThrows(UserAdministrationService.UserAdministrationException.class,
                () -> userAdministrationService.disableUser(admin.getId(), "another-admin"));

        assertTrue(userRepository.findById(admin.getId()).orElseThrow().isEnabled());
    }

    @Test
    void doesNotAllowAdministratorsToDisableTheirOwnAccount() throws Exception {
        CastroUser admin = userRepository.findByUsername("admin").orElseThrow();

        mockMvc.perform(post("/system-preferences/users/{id}/disable", admin.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertTrue(userRepository.findById(admin.getId()).orElseThrow().isEnabled());
    }

    private CastroUser createUser(String username, String email, String role) {
        CastroUser user = new CastroUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setName(username);
        user.setPasswordHash(passwordEncoder.encode("password"));
        user.setRole(role);
        return user;
    }
}

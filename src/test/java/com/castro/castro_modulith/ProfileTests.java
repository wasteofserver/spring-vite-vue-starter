package com.castro.castro_modulith;

import com.castro.castro_modulith.system.ProfileMailService;
import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:sqlite:file:profile-tests?mode=memory&cache=shared",
        "spring.mail.host=smtp.example.com", "spring.mail.port=2525", "spring.mail.username=mailer@example.com",
        "spring.mail.password=secret-password", "app.mail.from=sender@example.com"})
@AutoConfigureMockMvc
class ProfileTests {
    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository users;
    @Autowired private PasswordEncoder passwords;
    @MockitoBean private ProfileMailService mail;

    @BeforeEach
    void setUp() {
        users.deleteAll();
        create("admin", "ADMIN");
        create("trader", "USER");
        reset(mail);
    }

    @Test
    void profileIsAvailableToEveryUserAndLinkedAboveSettings() throws Exception {
        mockMvc.perform(get("/").with(user("trader").roles("USER")))
                .andExpect(content().string(containsString("href=\"/profile\"")))
                .andExpect(content().string(not(containsString("href=\"/settings\""))));
        mockMvc.perform(get("/profile").with(user("trader").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("trader@example.com")))
                .andExpect(content().string(not(containsString("Send test email"))));
        mockMvc.perform(get("/profile")).andExpect(status().is3xxRedirection());
    }

    @Test
    void administratorCanAccessAnotherProfileButNormalUserCannot() throws Exception {
        Long id = users.findByUsername("trader").orElseThrow().getId();
        mockMvc.perform(get("/settings/users").with(user("admin").roles("ADMIN")))
                .andExpect(content().string(containsString("/settings/users/" + id)));
        mockMvc.perform(get("/settings/users/{id}", id).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("trader@example.com")))
                .andExpect(content().string(not(containsString("Change password"))))
                .andExpect(content().string(not(containsString("Send test email"))));
        mockMvc.perform(get("/settings/users/{id}", id).with(user("trader").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/settings/users/{id}", id).with(user("trader").roles("USER")).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void updatesOwnProfile() throws Exception {
        mockMvc.perform(post("/profile").with(user("trader").roles("USER")).with(csrf())
                        .param("username", "renamed").param("name", "New Name")
                        .param("email", "new@example.com").param("avatarUrl", "https://example.com/avatar.png"))
                .andExpect(redirectedUrl("/profile"));
        CastroUser updated = users.findByUsername("renamed").orElseThrow();
        assertEquals("New Name", updated.getName());
        assertEquals("new@example.com", updated.getEmail());
        assertEquals("https://example.com/avatar.png", updated.getAvatarUrl());
        mockMvc.perform(get("/profile").with(user("renamed").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://example.com/avatar.png")));
    }

    @Test
    void changesOwnPasswordAndUsesItForLogin() throws Exception {
        mockMvc.perform(get("/profile").with(user("trader").roles("USER")))
                .andExpect(content().string(containsString("Change password")));
        mockMvc.perform(post("/profile/password").with(user("trader").roles("USER")).with(csrf())
                        .param("currentPassword", "password").param("newPassword", "new-password")
                        .param("confirmPassword", "new-password").param("username", "admin"))
                .andExpect(redirectedUrl("/profile"))
                .andExpect(flash().attribute("successMessage", "Password updated successfully."));
        String hash = users.findByUsername("trader").orElseThrow().getPasswordHash();
        assertTrue(passwords.matches("new-password", hash));
        assertNotEquals("new-password", hash);
        assertTrue(passwords.matches("password", users.findByUsername("admin").orElseThrow().getPasswordHash()));
        mockMvc.perform(post("/login").with(csrf()).param("username", "trader").param("password", "password"))
                .andExpect(redirectedUrl("/login?error"));
        mockMvc.perform(post("/login").with(csrf()).param("username", "trader").param("password", "new-password"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void rejectsInvalidPasswordChangesAndDoesNotEchoSecrets() throws Exception {
        mockMvc.perform(post("/profile/password").with(user("trader").roles("USER")).with(csrf())
                        .param("currentPassword", "wrong-secret").param("newPassword", "new-secret")
                        .param("confirmPassword", "new-secret"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("passwordForm", "currentPassword"))
                .andExpect(content().string(not(containsString("wrong-secret"))))
                .andExpect(content().string(not(containsString("new-secret"))));
        mockMvc.perform(post("/profile/password").with(user("trader").roles("USER")).with(csrf())
                        .param("currentPassword", "password").param("newPassword", "new-password")
                        .param("confirmPassword", "different"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("passwordForm", "confirmPassword"));
        mockMvc.perform(post("/profile/password").with(user("trader").roles("USER")).with(csrf())
                        .param("currentPassword", "password").param("newPassword", "x").param("confirmPassword", "x"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("passwordForm", "newPassword"));
        mockMvc.perform(post("/profile/password").with(user("trader").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/profile/password").with(csrf()))
                .andExpect(status().is3xxRedirection());
        assertTrue(passwords.matches("password", users.findByUsername("trader").orElseThrow().getPasswordHash()));
    }

    @Test
    void rejectsDuplicateAndInvalidProfileDetails() throws Exception {
        mockMvc.perform(post("/profile").with(user("trader").roles("USER")).with(csrf())
                        .param("username", "admin").param("name", "Trader")
                        .param("email", "trader@example.com").param("avatarUrl", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("already taken")));
        mockMvc.perform(post("/profile").with(user("trader").roles("USER")).with(csrf())
                        .param("username", "trader").param("name", "Trader")
                        .param("email", "invalid").param("avatarUrl", "javascript:alert(1)"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "email", "avatarUrl"));
        assertEquals("trader@example.com", users.findByUsername("trader").orElseThrow().getEmail());
    }

    @Test
    void administratorCanUpdateAnotherProfile() throws Exception {
        Long id = users.findByUsername("trader").orElseThrow().getId();
        mockMvc.perform(post("/settings/users/{id}", id).with(user("admin").roles("ADMIN")).with(csrf())
                        .param("username", "trader").param("name", "Updated Trader")
                        .param("email", "updated@example.com").param("avatarUrl", ""))
                .andExpect(redirectedUrl("/settings/users/" + id));
        assertEquals("Updated Trader", users.findById(id).orElseThrow().getName());
        assertEquals("updated@example.com", users.findById(id).orElseThrow().getEmail());
        mockMvc.perform(get("/settings/users/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void testEmailUsesTheAuthenticatedUsersStoredAddressAndReportsFailures() throws Exception {
        mockMvc.perform(get("/settings/email").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("smtp.example.com")))
                .andExpect(content().string(containsString("2525")))
                .andExpect(content().string(containsString("mailer@example.com")))
                .andExpect(content().string(containsString("sender@example.com")))
                .andExpect(content().string(containsString("admin@example.com")))
                .andExpect(content().string(containsString("/settings/email/test")))
                .andExpect(content().string(not(containsString("secret-password"))));
        mockMvc.perform(get("/settings/email").with(user("trader").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/settings/email/test").with(user("trader").roles("USER")).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/settings/email/test").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("email", "someone@example.com"))
                .andExpect(redirectedUrl("/settings/email"))
                .andExpect(flash().attribute("successMessage", "Test email sent to admin@example.com."));
        verify(mail).sendTestEmail("admin@example.com");
        doThrow(new IllegalStateException("Mail is not configured.")).when(mail).sendTestEmail("admin@example.com");
        mockMvc.perform(post("/settings/email/test").with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(flash().attribute("errorMessage", "Mail is not configured."));
        mockMvc.perform(post("/settings/email/test").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    private void create(String username, String role) {
        CastroUser user = new CastroUser();
        user.setUsername(username);
        user.setName(username);
        user.setEmail(username + "@example.com");
        user.setRole(role);
        user.setPasswordHash(passwords.encode("password"));
        users.saveAndFlush(user);
    }
}
package com.castro.castro_modulith;

import com.castro.castro_modulith.settings.EmailSettingsController;
import com.castro.castro_modulith.settings.SettingsController;
import com.castro.castro_modulith.users.ProfileController;
import com.castro.castro_modulith.users.UserCreationForm;
import com.castro.castro_modulith.users.UserManagementController;
import com.castro.castro_modulith.users.UserAdministrationService;
import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.BuildProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.modulith.core.ApplicationModule;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.text.MatchesPattern.matchesPattern;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:sqlite:file:application-tests?mode=memory&cache=shared")
@AutoConfigureMockMvc
class CastroModulithApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BuildProperties buildProperties;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static Set<String> extractStaticResourcePaths(String html) {
        Set<String> paths = new LinkedHashSet<>();

        Pattern attributePattern = Pattern.compile(
                "\\b(?:src|href)=[\"']([^\"']+)[\"']",
                Pattern.CASE_INSENSITIVE
        );

        Matcher matcher = attributePattern.matcher(html);
        while (matcher.find()) {
            String path = matcher.group(1);

            if (isLocalStaticResourcePath(path)) {
                paths.add(stripQueryStringAndFragment(path));
            }
        }

        return paths;
    }

    private static boolean isLocalStaticResourcePath(String path) {
        return path.startsWith("/vite/assets/")
                || path.startsWith("/css/")
                || path.startsWith("/js/")
                || path.startsWith("/img/")
                || path.startsWith("/images/");
    }

    private static String stripQueryStringAndFragment(String path) {
        int queryIndex = path.indexOf('?');
        int fragmentIndex = path.indexOf('#');

        int endIndex = path.length();

        if (queryIndex >= 0) {
            endIndex = queryIndex;
        }

        if (fragmentIndex >= 0) {
            endIndex = Math.min(endIndex, fragmentIndex);
        }

        return path.substring(0, endIndex);
    }

    @BeforeEach
    void ensureMockUsersExist() {
        ensureUser("test-user");
        ensureUser("user");
    }

    private void ensureUser(String username) {
        if (userRepository.existsByUsername(username)) {
            return;
        }
        CastroUser user = new CastroUser();
        user.setUsername(username);
        user.setEmail(username + "@example.com");
        user.setName(username);
        user.setPasswordHash(passwordEncoder.encode("password"));
        user.setRole("USER");
        userRepository.save(user);
    }

    private void assertAllStaticResourcesAreServed(String html) throws Exception {
        for (String resourcePath : extractStaticResourcePaths(html)) {
            mockMvc.perform(get(resourcePath).with(user("test-user").roles("USER")))
                    .andExpect(status().isOk());
        }
    }

    @Test
    @WithMockUser
    void rendersHelloWorldAndServesBuiltFrontendAssets() throws Exception {
        MvcResult result = mockMvc.perform(get("/").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(view().name("hello/templates/hello_index"))
                .andExpect(content().string(containsString("Hello, world!")))
                .andExpect(content().string(matchesPattern("(?s).*?/vite/assets/global-[^\"']+\\.css.*")))
                .andExpect(content().string(matchesPattern("(?s).*?/vite/assets/global-[^\"']+\\.js.*")))
                .andExpect(content().string(matchesPattern("(?s).*?/vite/assets/hello-[^\"']+\\.css.*")))
                .andExpect(content().string(matchesPattern("(?s).*?/vite/assets/hello-[^\"']+\\.js.*")))
                .andReturn();

        assertAllStaticResourcesAreServed(result.getResponse().getContentAsString());
    }

    @Test
    void rendersUsersPageAndServesBuiltFrontendAssets() throws Exception {
        MvcResult result = mockMvc.perform(get("/settings/users").with(user("test-user").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(view().name("users/templates/system_preferences_users"))
                .andExpect(content().string(matchesPattern("(?s).*?/vite/assets/users-[^\"']+\\.js.*")))
                .andReturn();

        assertAllStaticResourcesAreServed(result.getResponse().getContentAsString());
    }

    @Test
    void redirectsAnonymousUsersToLogin() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void rendersPomVersionInSharedFooter() throws Exception {
        String version = buildProperties.getVersion();

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(version)));

        mockMvc.perform(get("/").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(version)));

        mockMvc.perform(get("/monitor").with(user("test-user").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(version)));
    }

    @Test
    void verifiesModuleBoundaries() {
        ApplicationModules.of(CastroModulithApplication.class).verify();
    }

    @Test
    void settingsAndUsersModulesOwnTheirWebComponents() {
        ApplicationModules modules = ApplicationModules.of(CastroModulithApplication.class);
        ApplicationModule settings = modules.getModuleByName("settings").orElseThrow();
        ApplicationModule users = modules.getModuleByName("users").orElseThrow();

        assertTrue(modules.getModuleByName("system").isEmpty());
        assertTrue(settings.contains(SettingsController.class));
        assertTrue(settings.contains(EmailSettingsController.class));
        assertTrue(users.contains(UserManagementController.class));
        assertTrue(users.contains(ProfileController.class));
        assertTrue(users.contains(UserCreationForm.class));
    }

    @Test
    void usersModuleExposesServiceButNotPersistenceInternals() {
        ApplicationModule users = ApplicationModules.of(CastroModulithApplication.class)
                .getModuleByName("users").orElseThrow();

        assertTrue(users.isExposed(UserAdministrationService.class));
        assertTrue(users.contains(CastroUser.class));
        assertTrue(users.contains(UserRepository.class));
        assertFalse(users.isExposed(CastroUser.class));
        assertFalse(users.isExposed(UserRepository.class));
    }

}

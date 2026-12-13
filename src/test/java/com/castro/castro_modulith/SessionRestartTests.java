package com.castro.castro_modulith;

import com.castro.castro_modulith.users.internal.CastroUser;
import com.castro.castro_modulith.users.internal.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.CookieManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class SessionRestartTests {
    @TempDir
    Path directory;

    @Test
    void authenticatedSessionSurvivesRestart() throws Exception {
        String database = directory.resolve("sessions.db").toString();
        CookieManager cookies = new CookieManager();
        HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

        try (ConfigurableApplicationContext context = start(database)) {
            CastroUser user = new CastroUser();
            user.setUsername("restart-user");
            user.setEmail("Restart@Example.com");
            user.setName("Restart User");
            user.setPasswordHash(context.getBean(PasswordEncoder.class).encode("password"));
            user.setRole("ADMIN");
            context.getBean(UserRepository.class).save(user);

            String base = baseUrl(context);
            HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(), HttpResponse.BodyHandlers.ofString());
            Matcher csrf = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(login.body());
            assertTrue(csrf.find(), login.body());
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("username=restart-user&password=password&_csrf=" + csrf.group(1)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, response.statusCode());
            assertEquals("/", response.headers().firstValue("Location").orElseThrow());
            assertAccountNavigation(getPage(client, base, "/"));
            assertAccountNavigation(getPage(client, base, "/monitor"));
        }

        try (ConfigurableApplicationContext context = start(database)) {
            String base = baseUrl(context);
            String homePage = getPage(client, base, "/");
            assertAccountNavigation(homePage);
            assertAccountNavigation(getPage(client, base, "/monitor"));
            Matcher csrf = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(homePage);
            assertTrue(csrf.find());
            HttpResponse<String> logout = client.send(HttpRequest.newBuilder(URI.create(base + "/logout"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("_csrf=" + csrf.group(1)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, logout.statusCode());
            assertEquals(302, getPageResponse(client, base, "/").statusCode());
        }
    }

    @Test
    void disablingAUserRevokesTheirPersistentSession() throws Exception {
        String database = directory.resolve("disabled-sessions.db").toString();
        CookieManager adminCookies = new CookieManager();
        CookieManager traderCookies = new CookieManager();
        HttpClient adminClient = HttpClient.newBuilder().cookieHandler(adminCookies).build();
        HttpClient traderClient = HttpClient.newBuilder().cookieHandler(traderCookies).build();

        try (ConfigurableApplicationContext context = start(database)) {
            PasswordEncoder passwordEncoder = context.getBean(PasswordEncoder.class);
            CastroUser admin = createUser("admin", "admin@example.com", "ADMIN", passwordEncoder);
            CastroUser trader = createUser("trader", "trader@example.com", "USER", passwordEncoder);
            context.getBean(UserRepository.class).save(admin);
            context.getBean(UserRepository.class).save(trader);

            String base = baseUrl(context);
            login(adminClient, base, "admin", "password");
            login(traderClient, base, "trader", "password");
            String traderHome = getPage(traderClient, base, "/");
            assertTrue(traderHome.contains("trader"), traderHome);
            assertTrue(traderHome.contains("Log out"), traderHome);
            assertFalse(traderHome.contains("href=\"/settings\""), traderHome);

            JdbcTemplate jdbcTemplate = context.getBean(JdbcTemplate.class);
            assertTrue(jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", Integer.class, "trader") > 0);

            String usersPage = getPage(adminClient, base, "/settings/users");
            String csrfToken = csrfToken(usersPage);
            HttpResponse<String> disable = adminClient.send(HttpRequest.newBuilder(
                            URI.create(base + "/settings/users/" + trader.getId() + "/disable"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("_csrf=" + encode(csrfToken)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, disable.statusCode());
            assertEquals("/settings/users", disable.headers().firstValue("Location").orElseThrow());
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?", Integer.class, "trader"));

            HttpResponse<String> revokedSession = getPageResponse(traderClient, base, "/");
            assertEquals(302, revokedSession.statusCode());
            assertEquals("/login", revokedSession.headers().firstValue("Location").orElseThrow());

            String loginToken = csrfToken(getPage(traderClient, base, "/login"));
            HttpResponse<String> disabledLogin = traderClient.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("username=trader&password=password&_csrf=" + encode(loginToken)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, disabledLogin.statusCode());
            assertEquals("/login?error", disabledLogin.headers().firstValue("Location").orElseThrow());
        }
    }

    @Test
    void renamingOwnAccountPreservesCurrentSessionAndRevokesOtherSessions() throws Exception {
        String database = directory.resolve("renamed-sessions.db").toString();
        HttpClient current = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        HttpClient other = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        try (ConfigurableApplicationContext context = start(database)) {
            context.getBean(UserRepository.class).save(createUser("trader", "trader@example.com", "USER",
                    context.getBean(PasswordEncoder.class)));
            String base = baseUrl(context);
            login(current, base, "trader", "password");
            login(other, base, "trader", "password");
            String token = csrfToken(getPage(current, base, "/profile"));
            HttpResponse<String> response = current.send(HttpRequest.newBuilder(URI.create(base + "/profile"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("username=renamed&name=Trader&email=trader%40example.com"
                            + "&avatarUrl=&_csrf=" + encode(token)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, response.statusCode());
            assertEquals("/profile", response.headers().firstValue("Location").orElseThrow());
            assertTrue(getPage(current, base, "/profile").contains("renamed"));
            assertEquals(302, getPageResponse(other, base, "/profile").statusCode());
            JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?",
                    Integer.class, "trader"));
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?",
                    Integer.class, "renamed"));
        }
    }

    @Test
    void changingPasswordPreservesCurrentSessionAndRevokesOtherSessions() throws Exception {
        String database = directory.resolve("password-sessions.db").toString();
        HttpClient current = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        HttpClient other = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        HttpClient anotherUser = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        try (ConfigurableApplicationContext context = start(database)) {
            PasswordEncoder passwords = context.getBean(PasswordEncoder.class);
            context.getBean(UserRepository.class).save(createUser("trader", "trader@example.com", "USER", passwords));
            context.getBean(UserRepository.class).save(createUser("other", "other@example.com", "USER", passwords));
            String base = baseUrl(context);
            login(current, base, "trader", "password");
            login(other, base, "trader", "password");
            login(anotherUser, base, "other", "password");
            String token = csrfToken(getPage(current, base, "/profile"));
            HttpResponse<String> response = current.send(HttpRequest.newBuilder(URI.create(base + "/profile/password"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("currentPassword=password&newPassword=new-password"
                            + "&confirmPassword=new-password&_csrf=" + encode(token)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, response.statusCode());
            assertEquals("/profile", response.headers().firstValue("Location").orElseThrow());
            assertTrue(getPage(current, base, "/profile").contains("Password updated successfully."));
            assertEquals(302, getPageResponse(other, base, "/profile").statusCode());
            assertEquals(200, getPageResponse(anotherUser, base, "/profile").statusCode());
            JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION WHERE PRINCIPAL_NAME = ?",
                    Integer.class, "trader"));
        }
    }

    private void assertAccountNavigation(String page) throws NoSuchAlgorithmException {
        assertTrue(page.contains("restart-user"), page);
        assertTrue(page.contains("https://www.gravatar.com/avatar/" + sha256("restart@example.com") + "?d=identicon&amp;s=30"), page);
        assertTrue(page.contains("Settings"), page);
        assertTrue(page.contains("/settings"), page);
        assertTrue(page.contains("Log out"), page);
        assertTrue(page.contains("action=\"/logout\""), page);
    }

    private String sha256(String value) throws NoSuchAlgorithmException {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.trim().toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        return java.util.HexFormat.of().formatHex(digest);
    }

    private CastroUser createUser(String username, String email, String role, PasswordEncoder passwordEncoder) {
        CastroUser user = new CastroUser();
        user.setUsername(username);
        user.setEmail(email);
        user.setName(username);
        user.setPasswordHash(passwordEncoder.encode("password"));
        user.setRole(role);
        return user;
    }

    private void login(HttpClient client, String base, String username, String password) throws Exception {
        String token = csrfToken(getPage(client, base, "/login"));
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(base + "/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=" + encode(username)
                        + "&password=" + encode(password) + "&_csrf=" + encode(token)))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(302, response.statusCode());
        assertEquals("/", response.headers().firstValue("Location").orElseThrow());
    }

    private String csrfToken(String page) {
        Matcher matcher = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(page);
        assertTrue(matcher.find(), page);
        return matcher.group(1);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private ConfigurableApplicationContext start(String database) {
        return new SpringApplicationBuilder(CastroModulithApplication.class).run(
                "--server.port=0", "--spring.datasource.url=jdbc:sqlite:" + database);
    }

    private String baseUrl(ConfigurableApplicationContext context) {
        return "http://localhost:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    private String getPage(HttpClient client, String base, String path) throws Exception {
        HttpResponse<String> response = getPageResponse(client, base, path);
        assertEquals(200, response.statusCode(), response.body());
        return response.body();
    }

    private HttpResponse<String> getPageResponse(HttpClient client, String base, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }
}

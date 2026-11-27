package com.castro.castro_modulith;

import com.castro.castro_modulith.auth.CastroUser;
import com.castro.castro_modulith.auth.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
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
            user.setEmail("restart@example.com");
            user.setName("Restart User");
            user.setPasswordHash(context.getBean(PasswordEncoder.class).encode("password"));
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
            assertEquals(200, getHome(client, base));
        }

        try (ConfigurableApplicationContext context = start(database)) {
            String base = baseUrl(context);
            assertEquals(200, getHome(client, base));
            String loginPage = client.send(HttpRequest.newBuilder(URI.create(base + "/login")).GET().build(), HttpResponse.BodyHandlers.ofString()).body();
            Matcher csrf = Pattern.compile("name=\"_csrf\"[^>]*value=\"([^\"]+)\"").matcher(loginPage);
            assertTrue(csrf.find());
            HttpResponse<String> logout = client.send(HttpRequest.newBuilder(URI.create(base + "/logout"))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString("_csrf=" + csrf.group(1)))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(302, logout.statusCode());
            assertEquals(302, getHome(client, base));
        }
    }

    private ConfigurableApplicationContext start(String database) {
        return new SpringApplicationBuilder(CastroModulithApplication.class).run(
                "--server.port=0", "--spring.datasource.url=jdbc:sqlite:" + database);
    }

    private String baseUrl(ConfigurableApplicationContext context) {
        return "http://localhost:" + ((WebServerApplicationContext) context).getWebServer().getPort();
    }

    private int getHome(HttpClient client, String base) throws Exception {
        return client.send(HttpRequest.newBuilder(URI.create(base + "/")).GET().build(), HttpResponse.BodyHandlers.ofString()).statusCode();
    }
}
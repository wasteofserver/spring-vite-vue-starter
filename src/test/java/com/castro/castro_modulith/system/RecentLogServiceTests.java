package com.castro.castro_modulith.system;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class RecentLogServiceTests {
    @TempDir
    Path directory;

    @Test
    void missingOrEmptyFileReturnsEmptyContent() throws IOException {
        Path file = directory.resolve("application.log");
        RecentLogService service = new RecentLogService(file.toString());
        assertEquals("", service.recentLogs());
        Files.createFile(file);
        assertEquals("", service.recentLogs());
    }

    @Test
    void returnsTheLastThousandLinesWithOrWithoutTrailingNewline() throws IOException {
        Path file = directory.resolve("application.log");
        String lines = IntStream.range(0, 1002).mapToObj(i -> "line " + i).reduce((a, b) -> a + "\n" + b).orElseThrow();
        RecentLogService service = new RecentLogService(file.toString());
        for (String suffix : new String[] {"", "\n"}) {
            Files.writeString(file, lines + suffix);
            String result = service.recentLogs();
            assertTrue(result.startsWith("line 2\n"));
            assertTrue(result.endsWith("line 1001" + suffix));
            assertEquals(1000, result.lines().count());
        }
    }

    @Test
    void byteLimitDropsPartialLineAndPreservesUtf8() throws IOException {
        Path file = directory.resolve("application.log");
        Files.writeString(file, "é".repeat(RecentLogService.MAX_BYTES) + "\nrecent ☃\n", StandardCharsets.UTF_8);
        assertEquals("recent ☃\n", new RecentLogService(file.toString()).recentLogs());
    }

    @Test
    void oversizedSingleLineDoesNotLeakPartialContent() throws IOException {
        Path file = directory.resolve("application.log");
        Files.writeString(file, "x".repeat(RecentLogService.MAX_BYTES + 1));
        assertEquals("", new RecentLogService(file.toString()).recentLogs());
    }

    @Test
    void readFailureIsNotReportedAsAnEmptyLog() {
        assertThrows(IOException.class, () -> new RecentLogService(directory.toString()).recentLogs());
    }

    @Test
    void contentEndpointReturnsUtf8PlainTextWithoutCaching() throws Exception {
        Path file = directory.resolve("application.log");
        Files.writeString(file, "recent ☃\n");
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SystemLogsController(new RecentLogService(file.toString()))).build();
        mvc.perform(get("/system/logs/content"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(new MediaType("text", "plain", StandardCharsets.UTF_8)))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(content().string("recent ☃\n"));
    }

    @Test
    void pageUsesSystemLogsViewAndBreadcrumbs() throws Exception {
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SystemLogsController(new RecentLogService(directory.resolve("app.log").toString()))).build();
        mvc.perform(get("/system/logs"))
                .andExpect(status().isOk())
                .andExpect(view().name("system/templates/logs"))
                .andExpect(model().attributeExists("crumbs"));
    }
}
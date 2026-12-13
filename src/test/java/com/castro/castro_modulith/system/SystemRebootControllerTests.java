package com.castro.castro_modulith.system;

import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class SystemRebootControllerTests {
    @Test
    void reportsCurrentApplicationAndJvmDetails() {
        ConfigurableApplicationContext context = mock(ConfigurableApplicationContext.class);
        long start = System.currentTimeMillis() - 12_000;
        when(context.getStartupDate()).thenReturn(start);

        var information = new SystemInformationService(context).information();
        assertTrue(information.uptimeSeconds() >= 12);
        assertEquals(Instant.ofEpochMilli(start), information.startedAt());
        assertTrue(information.heapUsedBytes() >= 0);
        assertTrue(information.nonHeapUsedBytes() >= 0);
        assertTrue(information.availableProcessors() > 0);
        assertTrue(information.threadCount() > 0);
        assertNotNull(information.javaVersion());
        assertNotNull(information.springBootVersion());
    }

    @Test
    void displaysInformationAndAcceptsOnlyOneRestartRequest() throws Exception {
        SystemInformationService information = mock(SystemInformationService.class);
        SystemRestartService restart = mock(SystemRestartService.class);
        when(restart.restart()).thenReturn(true, false);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new SystemRebootController(information, restart)).build();

        mvc.perform(get("/system/reboot"))
                .andExpect(status().isOk())
                .andExpect(view().name("system/templates/reboot"))
                .andExpect(model().attributeExists("crumbs"));
        mvc.perform(post("/system/reboot"))
                .andExpect(status().isAccepted())
                .andExpect(header().string("Cache-Control", "no-store"));
        mvc.perform(post("/system/reboot"))
                .andExpect(status().isConflict());
        verify(restart, times(2)).restart();
    }
}
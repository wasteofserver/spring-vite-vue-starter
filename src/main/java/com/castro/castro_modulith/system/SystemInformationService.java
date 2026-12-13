package com.castro.castro_modulith.system;

import org.springframework.boot.SpringBootVersion;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.time.Instant;

@Service
public class SystemInformationService {
    private final ConfigurableApplicationContext context;

    public SystemInformationService(ConfigurableApplicationContext context) {
        this.context = context;
    }

    public InstanceInformation information() {
        var memory = ManagementFactory.getMemoryMXBean();
        var heap = memory.getHeapMemoryUsage();
        long startedAt = context.getStartupDate();
        return new InstanceInformation(Math.max(0, (System.currentTimeMillis() - startedAt) / 1000),
                heap.getUsed(), heap.getMax(), memory.getNonHeapMemoryUsage().getUsed(),
                Runtime.getRuntime().availableProcessors(), ManagementFactory.getThreadMXBean().getThreadCount(),
                System.getProperty("java.version"), SpringBootVersion.getVersion(), Instant.ofEpochMilli(startedAt));
    }

    public record InstanceInformation(long uptimeSeconds, long heapUsedBytes, long heapMaxBytes,
                                      long nonHeapUsedBytes, int availableProcessors, int threadCount,
                                      String javaVersion, String springBootVersion, Instant startedAt) {
    }
}
package com.castro.castro_modulith.system;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Service;
import org.springframework.util.ClassUtils;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class SystemRestartService {
    private static final Logger log = LoggerFactory.getLogger(SystemRestartService.class);

    private final ConfigurableApplicationContext context;
    private final ApplicationArguments arguments;
    private final AtomicBoolean restarting = new AtomicBoolean();

    @Value("${spring.profiles.active:}")
    private String activeProfiles;

    public SystemRestartService(ConfigurableApplicationContext context, ApplicationArguments arguments) {
        this.context = context;
        this.arguments = arguments;
    }

    public boolean restart() {
        if(Arrays.asList(activeProfiles.split(",")).contains("dev")) {
            return true;
        }

        if (!restarting.compareAndSet(false, true)) {
            return false;
        }
        String[] sourceArgs = arguments.getSourceArgs();
        String[] sources = context.getBeanNamesForAnnotation(SpringBootApplication.class);
        if (sources.length != 1) {
            restarting.set(false);
            throw new IllegalStateException("Expected exactly one Spring Boot application configuration");
        }
        Class<?> sourceType = context.getType(sources[0]);
        if (sourceType == null) {
            restarting.set(false);
            throw new IllegalStateException("Cannot determine Spring Boot application configuration");
        }
        Class<?> applicationClass = ClassUtils.getUserClass(sourceType);
        Thread restartThread = new Thread(() -> {
            try {
                context.close();
                SpringApplication.run(applicationClass, sourceArgs);
            } catch (Exception ex) {
                log.error("Application restart failed", ex);
            }
        }, "system-restart");
        restartThread.setDaemon(false);
        restartThread.start();
        return true;
    }
}

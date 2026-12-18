package com.example.demo.health;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;

@Component
public class StartupIndicator {

    private static final Path INDICATOR = Path.of("target/startup-indicator.txt");

    @EventListener(ApplicationReadyEvent.class)
    public void onReady(ApplicationReadyEvent ev) {
        try {
            Files.createDirectories(INDICATOR.getParent());
            String content = "STARTED at " + Instant.now().toString() + System.lineSeparator();
            Files.writeString(INDICATOR, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            // Log to stderr; avoid adding logging dependencies here
            System.err.println("Failed to write startup indicator: " + e.getMessage());
        }
    }
}


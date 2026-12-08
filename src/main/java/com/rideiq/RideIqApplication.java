package com.rideiq;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.rideiq.config.RideIqProperties;

/**
 * RideIQ - Smart Vehicle & Fuel Analytics System.
 * Tagline: Smarter Rides. Better Mileage.
 */
@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(RideIqProperties.class)
public class RideIqApplication {

    public static void main(String[] args) {
        loadLocalDotEnvIfPresent();
        SpringApplication.run(RideIqApplication.class, args);
    }

    /**
     * Loads key=value pairs from a local .env file into JVM system properties
     * when not already defined in the OS environment.
     */
    static void loadLocalDotEnvIfPresent() {
        Path envPath = Path.of(".env");
        if (!Files.isRegularFile(envPath)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(envPath, StandardCharsets.UTF_8);
            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String val = line.substring(eq + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\"")) || (val.startsWith("'") && val.endsWith("'"))) {
                    val = val.substring(1, val.length() - 1);
                }
                if (!key.isEmpty() && System.getenv(key) == null && System.getProperty(key) == null) {
                    System.setProperty(key, val);
                }
            }
        } catch (IOException ignored) {
            // Non-fatal: fall back to standard OS environment variables
        }
    }
}

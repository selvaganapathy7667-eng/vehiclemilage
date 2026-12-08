package com.rideiq.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Strongly-typed configuration properties for RideIQ custom settings.
 */
@ConfigurationProperties(prefix = "rideiq")
public class RideIqProperties {

    private String uploadDir = "uploads/receipts";
    private boolean demoSeed = false;
    private Ollama ollama = new Ollama();

    public String getUploadDir() {
        return uploadDir;
    }

    public void setUploadDir(String uploadDir) {
        this.uploadDir = uploadDir;
    }

    public boolean isDemoSeed() {
        return demoSeed;
    }

    public void setDemoSeed(boolean demoSeed) {
        this.demoSeed = demoSeed;
    }

    public Ollama getOllama() {
        return ollama;
    }

    public void setOllama(Ollama ollama) {
        this.ollama = ollama;
    }

    public static class Ollama {
        private boolean enabled = false;
        private String url = "http://127.0.0.1:11434";
        private String model = "llama3.2";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }
}

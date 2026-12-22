package com.example.apicontract.config;

import java.net.URI;
import java.util.Objects;

public record TestConfig(String environment, String baseUrl, int maxGetAttempts) {
    public static final int DEFAULT_MAX_GET_ATTEMPTS = 3;
    public static final int MAX_ALLOWED_GET_ATTEMPTS = 5;

    public TestConfig {
        if (environment == null || environment.isBlank()) {
            throw new IllegalArgumentException("Test environment must not be blank");
        }
        Objects.requireNonNull(baseUrl, "API base URL must not be null");
        URI uri = URI.create(baseUrl);
        if (!uri.isAbsolute() || uri.getHost() == null) {
            throw new IllegalArgumentException("API base URL must be an absolute URL: " + baseUrl);
        }
        if (maxGetAttempts < 1 || maxGetAttempts > MAX_ALLOWED_GET_ATTEMPTS) {
            throw new IllegalArgumentException(
                    "Maximum GET attempts must be between 1 and " + MAX_ALLOWED_GET_ATTEMPTS);
        }
    }

    public static TestConfig fromSystem() {
        String environment = System.getProperty("test.environment", "local");
        String baseUrl = System.getProperty(
                "api.baseUrl",
                System.getenv().getOrDefault("API_BASE_URL", "http://localhost:8089"));
        String configuredAttempts = System.getProperty(
                "api.getMaxAttempts",
                System.getenv().getOrDefault(
                        "API_GET_MAX_ATTEMPTS",
                        Integer.toString(DEFAULT_MAX_GET_ATTEMPTS)));
        return new TestConfig(environment, baseUrl, Integer.parseInt(configuredAttempts));
    }

    public TestConfig withBaseUrl(String newBaseUrl) {
        return new TestConfig(environment, newBaseUrl, maxGetAttempts);
    }

    public TestConfig withMaxGetAttempts(int newMaxGetAttempts) {
        return new TestConfig(environment, baseUrl, newMaxGetAttempts);
    }
}

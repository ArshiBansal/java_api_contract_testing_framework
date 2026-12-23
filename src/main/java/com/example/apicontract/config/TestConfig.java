package com.example.apicontract.config;

import java.net.URI;
import java.util.Objects;

public record TestConfig(
        String environment,
        String baseUrl,
        int maxGetAttempts,
        int requestTimeoutMillis,
        int initialRetryBackoffMillis,
        int maxRetryBackoffMillis) {
    public static final int DEFAULT_MAX_GET_ATTEMPTS = 3;
    public static final int MAX_ALLOWED_GET_ATTEMPTS = 5;
    public static final int DEFAULT_REQUEST_TIMEOUT_MILLIS = 2_000;
    public static final int DEFAULT_INITIAL_RETRY_BACKOFF_MILLIS = 100;
    public static final int DEFAULT_MAX_RETRY_BACKOFF_MILLIS = 1_000;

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
        if (requestTimeoutMillis < 1) {
            throw new IllegalArgumentException("Request timeout must be greater than zero milliseconds");
        }
        if (initialRetryBackoffMillis < 0 || maxRetryBackoffMillis < 0) {
            throw new IllegalArgumentException("GET retry backoff values must not be negative");
        }
        if (maxRetryBackoffMillis < initialRetryBackoffMillis) {
            throw new IllegalArgumentException(
                    "Maximum GET retry backoff must be greater than or equal to the initial backoff");
        }
    }

    public TestConfig(String environment, String baseUrl, int maxGetAttempts) {
        this(
                environment,
                baseUrl,
                maxGetAttempts,
                DEFAULT_REQUEST_TIMEOUT_MILLIS,
                DEFAULT_INITIAL_RETRY_BACKOFF_MILLIS,
                DEFAULT_MAX_RETRY_BACKOFF_MILLIS);
    }

    public static TestConfig fromSystem() {
        String environment = setting("test.environment", null, "local");
        String baseUrl = setting("api.baseUrl", "API_BASE_URL", "http://localhost:8089");
        int maxGetAttempts = integerSetting(
                "api.getMaxAttempts",
                "API_GET_MAX_ATTEMPTS",
                DEFAULT_MAX_GET_ATTEMPTS);
        int requestTimeoutMillis = integerSetting(
                "api.requestTimeoutMillis",
                "API_REQUEST_TIMEOUT_MILLIS",
                DEFAULT_REQUEST_TIMEOUT_MILLIS);
        int initialRetryBackoffMillis = integerSetting(
                "api.getRetryInitialBackoffMillis",
                "API_GET_RETRY_INITIAL_BACKOFF_MILLIS",
                DEFAULT_INITIAL_RETRY_BACKOFF_MILLIS);
        int maxRetryBackoffMillis = integerSetting(
                "api.getRetryMaxBackoffMillis",
                "API_GET_RETRY_MAX_BACKOFF_MILLIS",
                DEFAULT_MAX_RETRY_BACKOFF_MILLIS);
        return new TestConfig(
                environment,
                baseUrl,
                maxGetAttempts,
                requestTimeoutMillis,
                initialRetryBackoffMillis,
                maxRetryBackoffMillis);
    }

    public TestConfig withBaseUrl(String newBaseUrl) {
        return new TestConfig(
                environment,
                newBaseUrl,
                maxGetAttempts,
                requestTimeoutMillis,
                initialRetryBackoffMillis,
                maxRetryBackoffMillis);
    }

    public TestConfig withMaxGetAttempts(int newMaxGetAttempts) {
        return new TestConfig(
                environment,
                baseUrl,
                newMaxGetAttempts,
                requestTimeoutMillis,
                initialRetryBackoffMillis,
                maxRetryBackoffMillis);
    }

    public TestConfig withRequestTimeoutMillis(int newRequestTimeoutMillis) {
        return new TestConfig(
                environment,
                baseUrl,
                maxGetAttempts,
                newRequestTimeoutMillis,
                initialRetryBackoffMillis,
                maxRetryBackoffMillis);
    }

    public TestConfig withRetryBackoffMillis(int initialMillis, int maximumMillis) {
        return new TestConfig(
                environment,
                baseUrl,
                maxGetAttempts,
                requestTimeoutMillis,
                initialMillis,
                maximumMillis);
    }

    private static String setting(String propertyName, String environmentName, String defaultValue) {
        String propertyValue = System.getProperty(propertyName);
        if (propertyValue != null) {
            return propertyValue;
        }
        if (environmentName != null) {
            String environmentValue = System.getenv(environmentName);
            if (environmentValue != null) {
                return environmentValue;
            }
        }
        return defaultValue;
    }

    private static int integerSetting(
            String propertyName,
            String environmentName,
            int defaultValue) {
        String value = setting(propertyName, environmentName, Integer.toString(defaultValue));
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Invalid value for " + propertyName + " (environment variable "
                            + environmentName + "): '" + value + "'; expected an integer",
                    exception);
        }
    }
}

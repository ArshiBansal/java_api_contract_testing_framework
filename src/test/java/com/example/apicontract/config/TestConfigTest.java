package com.example.apicontract.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestConfigTest {
    private static final String[] PROPERTY_NAMES = {
            "test.environment",
            "api.baseUrl",
            "api.getMaxAttempts",
            "api.requestTimeoutMillis",
            "api.getRetryInitialBackoffMillis",
            "api.getRetryMaxBackoffMillis"
    };

    private final Map<String, String> originalProperties = new HashMap<>();

    @BeforeEach
    void captureProperties() {
        for (String propertyName : PROPERTY_NAMES) {
            originalProperties.put(propertyName, System.getProperty(propertyName));
            System.clearProperty(propertyName);
        }
        System.setProperty("test.environment", "local");
        System.setProperty("api.baseUrl", "http://localhost:8089");
        System.setProperty("api.getMaxAttempts", "3");
        System.setProperty("api.requestTimeoutMillis", "2000");
        System.setProperty("api.getRetryInitialBackoffMillis", "100");
        System.setProperty("api.getRetryMaxBackoffMillis", "1000");
    }

    @AfterEach
    void restoreProperties() {
        for (String propertyName : PROPERTY_NAMES) {
            String originalValue = originalProperties.get(propertyName);
            if (originalValue == null) {
                System.clearProperty(propertyName);
            } else {
                System.setProperty(propertyName, originalValue);
            }
        }
    }

    @Test
    void systemPropertiesConfigureAttemptsTimeoutAndBackoff() {
        System.setProperty("api.baseUrl", "http://localhost:9000");
        System.setProperty("api.getMaxAttempts", "4");
        System.setProperty("api.requestTimeoutMillis", "750");
        System.setProperty("api.getRetryInitialBackoffMillis", "25");
        System.setProperty("api.getRetryMaxBackoffMillis", "200");

        TestConfig config = TestConfig.fromSystem();

        assertEquals(4, config.maxGetAttempts());
        assertEquals(750, config.requestTimeoutMillis());
        assertEquals(25, config.initialRetryBackoffMillis());
        assertEquals(200, config.maxRetryBackoffMillis());
    }

    @Test
    void nonIntegerAttemptCountHasASettingSpecificError() {
        System.setProperty("api.getMaxAttempts", "2.5");

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                TestConfig::fromSystem);

        assertTrue(exception.getMessage().contains("api.getMaxAttempts"));
        assertTrue(exception.getMessage().contains("expected an integer"));
    }

    @Test
    void attemptCountMustBeBetweenOneAndFive() {
        for (int attempts = 1; attempts <= TestConfig.MAX_ALLOWED_GET_ATTEMPTS; attempts++) {
            System.setProperty("api.getMaxAttempts", Integer.toString(attempts));
            assertEquals(attempts, TestConfig.fromSystem().maxGetAttempts());
        }

        System.setProperty("api.getMaxAttempts", "6");
        assertThrows(IllegalArgumentException.class, TestConfig::fromSystem);
    }

    @Test
    void existingThreeArgumentConstructionUsesDefaultTimeoutAndBackoff() {
        TestConfig config = new TestConfig("local", "http://localhost:8089", 2);

        assertEquals(TestConfig.DEFAULT_REQUEST_TIMEOUT_MILLIS, config.requestTimeoutMillis());
        assertEquals(TestConfig.DEFAULT_INITIAL_RETRY_BACKOFF_MILLIS, config.initialRetryBackoffMillis());
        assertEquals(TestConfig.DEFAULT_MAX_RETRY_BACKOFF_MILLIS, config.maxRetryBackoffMillis());
    }

    @Test
    void maximumBackoffCannotBeLessThanInitialBackoff() {
        assertThrows(
                IllegalArgumentException.class,
                () -> TestConfig.fromSystem().withRetryBackoffMillis(20, 10));
    }
}

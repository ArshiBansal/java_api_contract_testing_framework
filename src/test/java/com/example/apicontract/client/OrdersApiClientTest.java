package com.example.apicontract.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OrdersApiClientTest {

    @Test
    void retryBackoffDoublesUntilTheConfiguredMaximum() {
        assertEquals(25, OrdersApiClient.calculateRetryBackoffMillis(1, 25, 100));
        assertEquals(50, OrdersApiClient.calculateRetryBackoffMillis(2, 25, 100));
        assertEquals(100, OrdersApiClient.calculateRetryBackoffMillis(3, 25, 100));
        assertEquals(100, OrdersApiClient.calculateRetryBackoffMillis(4, 25, 100));
    }

    @Test
    void retryBackoffCanBeDisabled() {
        assertEquals(0, OrdersApiClient.calculateRetryBackoffMillis(3, 0, 0));
    }
}

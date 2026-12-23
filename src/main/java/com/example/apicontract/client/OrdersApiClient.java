package com.example.apicontract.client;

import com.example.apicontract.config.TestConfig;
import com.example.apicontract.model.CreateOrderRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.net.SocketTimeoutException;

import static io.restassured.RestAssured.given;

public final class OrdersApiClient {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final RequestSpecification requestSpecification;
    private final int maxGetAttempts;
    private final int initialRetryBackoffMillis;
    private final int maxRetryBackoffMillis;

    public OrdersApiClient(TestConfig config) {
        this.maxGetAttempts = config.maxGetAttempts();
        this.initialRetryBackoffMillis = config.initialRetryBackoffMillis();
        this.maxRetryBackoffMillis = config.maxRetryBackoffMillis();
        this.requestSpecification = new RequestSpecBuilder()
                .setBaseUri(config.baseUrl())
                .setBasePath("/api/v1")
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .setConfig(RestAssuredConfig.config().httpClient(
                        HttpClientConfig.httpClientConfig()
                                .setParam("http.connection.timeout", config.requestTimeoutMillis())
                                .setParam("http.socket.timeout", config.requestTimeoutMillis())))
                .build();
    }

    public Response getOrder(String orderId, String bearerToken) {
        for (int attempt = 1; ; attempt++) {
            Response response;
            try {
                response = request(bearerToken)
                        .when()
                        .get("/orders/{orderId}", orderId);
            } catch (Exception exception) {
                Throwable cause = exception;
                while (cause != null) {
                    if (cause instanceof SocketTimeoutException) {
                        throw new IllegalStateException(
                                "GET request for order " + orderId + " timed out",
                                exception);
                    }
                    cause = cause.getCause();
                }
                if (exception instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }
                throw new IllegalStateException(
                        "GET request for order " + orderId + " failed",
                        exception);
            }
            if (!isRetryableServerResponse(response.statusCode()) || attempt >= maxGetAttempts) {
                return response;
            }
            sleepBeforeRetry(retryBackoffMillis(attempt));
        }
    }

    public io.restassured.response.Response createOrder(
            CreateOrderRequest order,
            String bearerToken) {
        try {
            return request(bearerToken)
                    .body(OBJECT_MAPPER.writeValueAsString(order))
                    .when()
                    .post("/orders");
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Could not serialize create-order request", exception);
        }
    }

    private RequestSpecification request(String bearerToken) {
        RequestSpecification request = given().spec(requestSpecification);
        if (bearerToken != null && !bearerToken.isBlank()) {
            request.header("Authorization", "Bearer " + bearerToken);
        }
        return request;
    }

    private boolean isRetryableServerResponse(int statusCode) {
        return statusCode == 500 || statusCode == 502 || statusCode == 503 || statusCode == 504;
    }

    private long retryBackoffMillis(int attempt) {
        return calculateRetryBackoffMillis(
                attempt,
                initialRetryBackoffMillis,
                maxRetryBackoffMillis);
    }

    static long calculateRetryBackoffMillis(int attempt, int initialMillis, int maximumMillis) {
        long delay = initialMillis;
        for (int retry = 1; retry < attempt && delay < maximumMillis; retry++) {
            delay = delay > maximumMillis / 2L
                    ? maximumMillis
                    : delay * 2;
        }
        return Math.min(delay, maximumMillis);
    }

    private void sleepBeforeRetry(long delayMillis) {
        if (delayMillis == 0) {
            return;
        }
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting before GET retry", exception);
        }
    }
}

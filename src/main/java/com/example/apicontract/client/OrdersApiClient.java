package com.example.apicontract.client;

import com.example.apicontract.config.TestConfig;
import com.example.apicontract.model.CreateOrderRequest;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import static io.restassured.RestAssured.given;

public final class OrdersApiClient {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final RequestSpecification requestSpecification;
    private final int maxGetAttempts;

    public OrdersApiClient(TestConfig config) {
        this.maxGetAttempts = config.maxGetAttempts();
        this.requestSpecification = new RequestSpecBuilder()
                .setBaseUri(config.baseUrl())
                .setBasePath("/api/v1")
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();
    }

    public Response getOrder(String orderId, String bearerToken) {
        for (int attempt = 1; ; attempt++) {
            Response response = request(bearerToken)
                    .when()
                    .get("/orders/{orderId}", orderId);
            if (!isRetryableServerResponse(response.statusCode()) || attempt >= maxGetAttempts) {
                return response;
            }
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
}

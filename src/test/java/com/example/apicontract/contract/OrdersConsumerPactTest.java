package com.example.apicontract.contract;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "Orders API")
class OrdersConsumerPactTest {

    @Pact(consumer = "Orders Web", provider = "Orders API")
    public V4Pact orderCanBeRetrieved(PactBuilder builder) {
        return builder
                .given("an order exists")
                .expectsToReceiveHttpInteraction("a request for order 1001", http ->
                        http.withRequest(request -> request
                                        .path("/api/v1/orders/1001")
                                        .method("GET")
                                        .headers(Map.of("Authorization", "Bearer demo-reader-token")))
                                .willRespondWith(response -> response
                                        .status(200)
                                        .headers(Map.of("Content-Type", "application/json"))
                                        .body(new PactDslJsonBody()
                                                .integerType("id", 1001)
                                                .stringType("status", "CONFIRMED")
                                                .numberType("total", 42.5)
                                                .stringType("currency", "USD"))))
                .toPact();
    }

    @Pact(consumer = "Orders Web", provider = "Orders API")
    public V4Pact orderCanBeCreated(PactBuilder builder) {
        return builder
                .given("an order can be created")
                .expectsToReceiveHttpInteraction("a request to create an order", http ->
                        http.withRequest(request -> request
                                        .path("/api/v1/orders")
                                        .method("POST")
                                        .headers(Map.of(
                                                "Authorization", "Bearer demo-admin-token",
                                                "Content-Type", "application/json"))
                                        .body(new PactDslJsonBody()
                                                .stringValue("sku", "BOOK-1")
                                                .integerValue("quantity", 2)))
                                .willRespondWith(response -> response
                                        .status(201)
                                        .headers(Map.of("Content-Type", "application/json"))
                                        .body(new PactDslJsonBody()
                                                .integerType("id", 2001)
                                                .stringType("status", "CREATED")
                                                .numberType("total", 25.0)
                                                .stringType("currency", "USD"))))
                .toPact();
    }

    @Test
    @PactTestFor(pactMethod = "orderCanBeRetrieved")
    void consumerCanReadAConfirmedOrder(MockServer mockServer) {
        given()
                .baseUri(mockServer.getUrl())
                .header("Authorization", "Bearer demo-reader-token")
                .when()
                .get("/api/v1/orders/1001")
                .then()
                .statusCode(200)
                .body("id", equalTo(1001))
                .body("status", equalTo("CONFIRMED"));
    }

    @Test
    @PactTestFor(pactMethod = "orderCanBeCreated")
    void consumerCanCreateAnOrder(MockServer mockServer) {
        given()
                .baseUri(mockServer.getUrl())
                .header("Authorization", "Bearer demo-admin-token")
                .contentType("application/json")
                .body("{\"sku\":\"BOOK-1\",\"quantity\":2}")
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(201)
                .body("id", equalTo(2001))
                .body("status", equalTo("CREATED"));
    }
}

package com.example.apicontract.contract;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.Pact;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.RequestResponsePact;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "Orders API")
class OrdersConsumerPactTest {

    @Pact(consumer = "Orders Web", provider = "Orders API")
    RequestResponsePact orderCanBeRetrieved(PactDslWithProvider builder) {
        return builder
                .given("an order exists")
                .uponReceiving("a request for order 1001")
                .path("/api/v1/orders/1001")
                .method("GET")
                .headers("Authorization", "Bearer demo-reader-token")
                .willRespondWith()
                .status(200)
                .headers("Content-Type", "application/json")
                .body(new PactDslJsonBody()
                        .integerType("id", 1001)
                        .stringType("status", "CONFIRMED")
                        .numberType("total", 42.5)
                        .stringType("currency", "USD"))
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
}

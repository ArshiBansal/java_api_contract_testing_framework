package com.example.apicontract.api;

import com.example.apicontract.OrdersApiApplication;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(
        classes = OrdersApiApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class OrdersApiIntegrationIT {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    private int port;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void createdOrderIsPersistedAndCanBeReadBack() {
        Response created = given()
                .port(port)
                .header("Authorization", "Bearer demo-admin-token")
                .contentType("application/json")
                .body("{\"sku\":\"BOOK-1\",\"quantity\":2}")
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(201)
                .body("status", equalTo("CREATED"))
                .extract()
                .response();
        Integer orderId = created.jsonPath().getInt("id");
        assertEquals(25.0, created.jsonPath().getObject("total", Number.class).doubleValue(), 0.001);

        Response readBack = given()
                .port(port)
                .header("Authorization", "Bearer demo-reader-token")
                .when()
                .get("/api/v1/orders/{orderId}", orderId)
                .then()
                .statusCode(200)
                .body("id", equalTo(orderId))
                .body("status", equalTo("CREATED"))
                .body("currency", equalTo("USD"))
                .extract()
                .response();
        assertEquals(25.0, readBack.jsonPath().getObject("total", Number.class).doubleValue(), 0.001);
    }

    @Test
    void apiRejectsMissingCredentialsAndInvalidOrders() {
        given()
                .port(port)
                .contentType("application/json")
                .body("{\"sku\":\"BOOK-1\",\"quantity\":2}")
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(401)
                .body("error", equalTo("unauthorized"));

        given()
                .port(port)
                .header("Authorization", "Bearer demo-admin-token")
                .contentType("application/json")
                .body("{\"sku\":\"\",\"quantity\":0}")
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(400)
                .body("error", equalTo("invalid_order"));
    }
}

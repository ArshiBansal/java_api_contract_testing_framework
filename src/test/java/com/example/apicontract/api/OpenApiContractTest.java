package com.example.apicontract.api;

import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import com.example.apicontract.model.CreateOrderRequest;
import com.example.apicontract.support.ApiTestSupport;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.equalTo;

class OpenApiContractTest extends ApiTestSupport {
    private static final String OPENAPI_SPEC = "src/test/resources/openapi/orders-api.yaml";

    @Test
    void successfulOrderResponseMatchesOpenApiSchema() {
        validatedRequest(READER_TOKEN)
                .when()
                .get("/api/v1/orders/1001")
                .then()
                .statusCode(200)
                .body("id", equalTo(1001))
                .body("currency", equalTo("USD"));
    }

    @Test
    void successfulCreateResponseMatchesOpenApiSchema() {
        validatedRequest(ADMIN_TOKEN)
                .contentType("application/json")
                .body(new CreateOrderRequest("BOOK-1", 2))
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(201)
                .body("id", equalTo(2001))
                .body("status", equalTo("CREATED"));
    }

    @Test
    void unauthorizedGetResponseMatchesOpenApiSchema() {
        validatedRequest(null)
                .when()
                .get("/api/v1/orders/1001")
                .then()
                .statusCode(401)
                .body("error", equalTo("unauthorized"));
    }

    @Test
    void invalidGetResponseMatchesOpenApiSchema() {
        validatedRequest(READER_TOKEN)
                .when()
                .get("/api/v1/orders/invalid")
                .then()
                .statusCode(400)
                .body("error", equalTo("invalid_order_id"));
    }

    @Test
    void forbiddenGetResponseMatchesOpenApiSchema() {
        validatedRequest(ADMIN_TOKEN)
                .when()
                .get("/api/v1/orders/1001")
                .then()
                .statusCode(403)
                .body("error", equalTo("insufficient_permissions"));
    }

    @Test
    void notFoundGetResponseMatchesOpenApiSchema() {
        validatedRequest(READER_TOKEN)
                .when()
                .get("/api/v1/orders/9999")
                .then()
                .statusCode(404)
                .body("error", equalTo("order_not_found"));
    }

    @Test
    void invalidCreateResponseMatchesOpenApiSchema() {
        validatedRequest(ADMIN_TOKEN)
                .contentType("application/json")
                .body(new CreateOrderRequest("REJECT-1", 1))
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(400)
                .body("error", equalTo("order_rejected"));
    }

    @Test
    void unauthorizedCreateResponseMatchesOpenApiSchema() {
        validatedRequest(null)
                .contentType("application/json")
                .body(new CreateOrderRequest("BOOK-1", 2))
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(401)
                .body("error", equalTo("unauthorized"));
    }

    @Test
    void forbiddenCreateResponseMatchesOpenApiSchema() {
        validatedRequest(READER_TOKEN)
                .contentType("application/json")
                .body(new CreateOrderRequest("BOOK-1", 2))
                .when()
                .post("/api/v1/orders")
                .then()
                .statusCode(403)
                .body("error", equalTo("insufficient_permissions"));
    }

    private io.restassured.specification.RequestSpecification validatedRequest(String bearerToken) {
        var request = io.restassured.RestAssured.given()
                .baseUri(apiBaseUrl())
                .accept("application/json")
                .filter(new OpenApiValidationFilter(OPENAPI_SPEC));
        if (bearerToken != null) {
            request.header("Authorization", "Bearer " + bearerToken);
        }
        return request;
    }
}

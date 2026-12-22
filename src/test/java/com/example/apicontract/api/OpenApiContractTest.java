package com.example.apicontract.api;

import com.example.apicontract.support.ApiTestSupport;
import com.atlassian.oai.validator.restassured.OpenApiValidationFilter;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

class OpenApiContractTest extends ApiTestSupport {
    private static final String OPENAPI_SPEC = "src/test/resources/openapi/orders-api.yaml";

    @Test
    void successfulOrderResponseMatchesOpenApiSchema() {
        given()
                .baseUri(apiBaseUrl())
                .header("Authorization", "Bearer " + READER_TOKEN)
                .filter(new OpenApiValidationFilter(OPENAPI_SPEC))
                .when()
                .get("/api/v1/orders/1001")
                .then()
                .statusCode(200)
                .body("id", equalTo(1001))
                .body("currency", equalTo("USD"));
    }
}

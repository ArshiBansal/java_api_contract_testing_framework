package com.example.apicontract.api;

import com.example.apicontract.client.OrdersApiClient;
import com.example.apicontract.config.TestConfig;
import com.example.apicontract.model.CreateOrderRequest;
import com.example.apicontract.model.OrderResponse;
import com.example.apicontract.support.ApiTestSupport;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.mapper.ObjectMapperType.JACKSON_2;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OrderApiTest extends ApiTestSupport {

    @Test
    void readerCanRetrieveAnExistingOrder() {
        Response response = ordersApi.getOrder("1001", READER_TOKEN);

        assertEquals(200, response.statusCode());
        OrderResponse order = response.as(OrderResponse.class, JACKSON_2);
        assertEquals(1001, order.id());
        assertEquals("CONFIRMED", order.status());
        assertEquals(42.5, order.total());
        assertEquals("USD", order.currency());
    }

    @Test
    void adminCanCreateAValidOrder() {
        Response response = ordersApi.createOrder(new CreateOrderRequest("BOOK-1", 2), ADMIN_TOKEN);

        assertEquals(201, response.statusCode());
        assertThat(response.jsonPath().getInt("id"), is(2001));
        assertThat(response.jsonPath().getString("status"), is("CREATED"));
    }

    @Test
    void requestWithoutCredentialsIsUnauthorized() {
        assertEquals(401, ordersApi.getOrder("1001", null).statusCode());
    }

    @Test
    void readerCannotCreateAnOrder() {
        assertEquals(403,
                ordersApi.createOrder(new CreateOrderRequest("BOOK-1", 2), READER_TOKEN).statusCode());
    }

    @Test
    void invalidOrderIsRejected() {
        assertEquals(400,
                ordersApi.createOrder(new CreateOrderRequest("", 0), ADMIN_TOKEN).statusCode());
    }

    @Test
    void unknownOrderReturnsNotFound() {
        assertEquals(404, ordersApi.getOrder("9999", READER_TOKEN).statusCode());
    }

    @Test
    void malformedOrderIdIsRejected() {
        assertEquals(400, ordersApi.getOrder("invalid", READER_TOKEN).statusCode());
    }

    @Test
    void administratorCannotReadOrders() {
        assertEquals(403, ordersApi.getOrder("1001", ADMIN_TOKEN).statusCode());
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503, 504})
    void getRetriesTransientServerResponsesAndReturnsRecovery(int statusCode) {
        String scenario = "order service recovers from " + statusCode;
        String path = "/api/v1/orders/1002";
        wireMock().stubFor(get(urlEqualTo(path))
                .inScenario(scenario)
                .whenScenarioStateIs(Scenario.STARTED)
                .willReturn(aResponse().withStatus(statusCode))
                .willSetStateTo("recovered"));
        wireMock().stubFor(get(urlEqualTo(path))
                .inScenario(scenario)
                .whenScenarioStateIs("recovered")
                .withHeader("Authorization", equalTo("Bearer " + READER_TOKEN))
                .willReturn(okJson(ORDER_JSON)));

        OrdersApiClient client = new OrdersApiClient(
                TestConfig.fromSystem()
                        .withBaseUrl(apiBaseUrl())
                        .withMaxGetAttempts(2)
                        .withRetryBackoffMillis(0, 0));
        Response response = client.getOrder("1002", READER_TOKEN);

        assertEquals(200, response.statusCode());
        wireMock().verify(2, getRequestedFor(urlEqualTo(path)));
    }

    @ParameterizedTest
    @ValueSource(ints = {500, 502, 503, 504})
    void getReturnsTheLastTransientResponseAfterExhaustingAttempts(int statusCode) {
        String path = "/api/v1/orders/1003";
        wireMock().stubFor(get(urlEqualTo(path)).willReturn(aResponse().withStatus(statusCode)));

        OrdersApiClient client = new OrdersApiClient(
                TestConfig.fromSystem()
                        .withBaseUrl(apiBaseUrl())
                        .withMaxGetAttempts(2)
                        .withRetryBackoffMillis(0, 0));
        Response response = client.getOrder("1003", READER_TOKEN);

        assertEquals(statusCode, response.statusCode());
        wireMock().verify(2, getRequestedFor(urlEqualTo(path)));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404})
    void getDoesNotRetryNonRetryableResponses(int statusCode) {
        String path = "/api/v1/orders/1004";
        wireMock().stubFor(get(urlEqualTo(path)).willReturn(aResponse().withStatus(statusCode)));

        OrdersApiClient client = new OrdersApiClient(
                TestConfig.fromSystem()
                        .withBaseUrl(apiBaseUrl())
                        .withMaxGetAttempts(3)
                        .withRetryBackoffMillis(0, 0));
        Response response = client.getOrder("1004", READER_TOKEN);

        assertEquals(statusCode, response.statusCode());
        wireMock().verify(1, getRequestedFor(urlEqualTo(path)));
    }

    @Test
    void postDoesNotRetryTransientServerResponse() {
        wireMock().resetAll();
        wireMock().stubFor(post(urlEqualTo("/api/v1/orders"))
                .willReturn(aResponse().withStatus(503)));

        Response response = ordersApi.createOrder(
                new CreateOrderRequest("BOOK-1", 2),
                ADMIN_TOKEN);

        assertEquals(503, response.statusCode());
        wireMock().verify(1, postRequestedFor(urlEqualTo("/api/v1/orders")));
    }

    @Test
    void getStopsWhenRequestTimesOut() {
        String path = "/api/v1/orders/1005";
        wireMock().stubFor(get(urlEqualTo(path))
                .willReturn(aResponse().withStatus(200).withFixedDelay(300)));
        OrdersApiClient client = new OrdersApiClient(
                TestConfig.fromSystem()
                        .withBaseUrl(apiBaseUrl())
                        .withRequestTimeoutMillis(50)
                        .withRetryBackoffMillis(0, 0));

        assertThrows(RuntimeException.class, () -> client.getOrder("1005", READER_TOKEN));
        wireMock().verify(1, getRequestedFor(urlEqualTo(path)));
    }
}

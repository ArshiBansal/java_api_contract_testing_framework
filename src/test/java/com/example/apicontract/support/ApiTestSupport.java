package com.example.apicontract.support;

import com.example.apicontract.client.OrdersApiClient;
import com.example.apicontract.config.TestConfig;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.absent;
import static com.github.tomakehurst.wiremock.client.WireMock.created;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

public abstract class ApiTestSupport {
    protected static final String READER_TOKEN = "demo-reader-token";
    protected static final String ADMIN_TOKEN = "demo-admin-token";
    protected static final String ORDER_JSON =
            "{\"id\":1001,\"status\":\"CONFIRMED\",\"total\":42.5,\"currency\":\"USD\"}";
    protected static final String CREATED_ORDER_JSON =
            "{\"id\":2001,\"status\":\"CREATED\",\"total\":25.0,\"currency\":\"USD\"}";

    private static WireMockServer wireMockServer;
    protected OrdersApiClient ordersApi;

    protected String apiBaseUrl() {
        return wireMockServer.baseUrl();
    }

    protected WireMockServer wireMock() {
        return wireMockServer;
    }

    @BeforeAll
    protected static void startMockApi() {
        wireMockServer = new WireMockServer(wireMockConfig().dynamicPort());
        wireMockServer.start();
    }

    @AfterAll
    protected static void stopMockApi() {
        if (wireMockServer != null) {
            wireMockServer.stop();
        }
    }

    @BeforeEach
    protected void configureMockApi() {
        wireMockServer.resetAll();
        wireMockServer.stubFor(get(urlEqualTo("/api/v1/orders/1001"))
                .atPriority(1)
                .withHeader("Authorization", equalTo("Bearer " + READER_TOKEN))
                .willReturn(okJson(ORDER_JSON)));
        wireMockServer.stubFor(get(urlEqualTo("/api/v1/orders/9999"))
                .atPriority(1)
                .withHeader("Authorization", equalTo("Bearer " + READER_TOKEN))
                .willReturn(aResponse().withStatus(404).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"order_not_found\"}")));
        wireMockServer.stubFor(get(urlEqualTo("/api/v1/orders/invalid"))
                .atPriority(1)
                .withHeader("Authorization", equalTo("Bearer " + READER_TOKEN))
                .willReturn(aResponse().withStatus(400).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"invalid_order_id\"}")));
        wireMockServer.stubFor(get(urlEqualTo("/api/v1/orders/1001"))
                .atPriority(2)
                .withHeader("Authorization", equalTo("Bearer " + ADMIN_TOKEN))
                .willReturn(aResponse().withStatus(403).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"insufficient_permissions\"}")));
        wireMockServer.stubFor(get(urlPathMatching("/api/v1/orders/.*"))
                .atPriority(5)
                .withHeader("Authorization", absent())
                .willReturn(aResponse().withStatus(401).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"unauthorized\"}")));
        wireMockServer.stubFor(get(urlPathMatching("/api/v1/orders/.*"))
                .atPriority(5)
                .withHeader("Authorization", matching("Bearer (?!demo-reader-token$).+"))
                .willReturn(aResponse().withStatus(401).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"unauthorized\"}")));

        wireMockServer.stubFor(post(urlEqualTo("/api/v1/orders"))
                .atPriority(1)
                .withHeader("Authorization", equalTo("Bearer " + ADMIN_TOKEN))
                .withRequestBody(matchingJsonPath("$.sku", equalTo("BOOK-1")))
                .withRequestBody(matchingJsonPath("$.quantity", equalTo("2")))
                .willReturn(created().withHeader("Content-Type", "application/json")
                        .withBody(CREATED_ORDER_JSON)));
        wireMockServer.stubFor(post(urlEqualTo("/api/v1/orders"))
                .atPriority(2)
                .withHeader("Authorization", equalTo("Bearer " + READER_TOKEN))
                .willReturn(aResponse().withStatus(403).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"insufficient_permissions\"}")));
        wireMockServer.stubFor(post(urlEqualTo("/api/v1/orders"))
                .atPriority(3)
                .withHeader("Authorization", equalTo("Bearer " + ADMIN_TOKEN))
                .withRequestBody(matchingJsonPath("$.sku", equalTo("")))
                .withRequestBody(matchingJsonPath("$.quantity", equalTo("0")))
                .willReturn(aResponse().withStatus(400).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"invalid_order\"}")));
        wireMockServer.stubFor(post(urlEqualTo("/api/v1/orders"))
                .atPriority(3)
                .withHeader("Authorization", equalTo("Bearer " + ADMIN_TOKEN))
                .withRequestBody(matchingJsonPath("$.sku", equalTo("REJECT-1")))
                .willReturn(aResponse().withStatus(400).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"order_rejected\"}")));
        wireMockServer.stubFor(post(urlPathEqualTo("/api/v1/orders"))
                .atPriority(5)
                .withHeader("Authorization", absent())
                .willReturn(aResponse().withStatus(401).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"unauthorized\"}")));
        wireMockServer.stubFor(post(urlPathEqualTo("/api/v1/orders"))
                .atPriority(5)
                .withHeader("Authorization", matching("Bearer (?!demo-admin-token$|demo-reader-token$).+"))
                .willReturn(aResponse().withStatus(401).withHeader("Content-Type", "application/json")
                        .withBody("{\"error\":\"unauthorized\"}")));

        ordersApi = new OrdersApiClient(
                TestConfig.fromSystem().withBaseUrl(apiBaseUrl()));
    }
}

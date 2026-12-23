package com.example.apicontract.contract;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import com.example.apicontract.OrdersApiApplication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

@Provider("Orders API")
@PactFolder("pacts")
@SpringBootTest(
        classes = OrdersApiApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
class OrdersProviderPactIT {
    @Container
    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @BeforeEach
    void configurePactTarget(PactVerificationContext context) {
        context.setTarget(new HttpTestTarget("127.0.0.1", port, "/"));
    }

    @State("an order exists")
    void anOrderExists() {
        resetOrdersAndSequence();
        jdbc.update(
                "INSERT INTO orders (id, sku, quantity, status, total, currency) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                1001L,
                "BOOK-1",
                2,
                "CONFIRMED",
                new BigDecimal("42.50"),
                "USD");
    }

    @State("an order can be created")
    void anOrderCanBeCreated() {
        resetOrdersAndSequence();
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifyPactAgainstSpringBootProvider(PactVerificationContext context) {
        context.verifyInteraction();
    }

    private void resetOrdersAndSequence() {
        jdbc.update("DELETE FROM orders");
        jdbc.execute("ALTER TABLE orders ALTER COLUMN id RESTART WITH 2001");
    }
}

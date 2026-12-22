package com.example.apicontract.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class LocalOrdersProvider implements AutoCloseable {
    private static final String ORDER_JSON =
            "{\"id\":1001,\"status\":\"CONFIRMED\",\"total\":42.5,\"currency\":\"USD\"}";

    private HttpServer server;

    public void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/v1/orders/1001", this::handleOrder);
        server.start();
    }

    public int port() {
        if (server == null) {
            throw new IllegalStateException("Provider has not been started");
        }
        return server.getAddress().getPort();
    }

    private void handleOrder(HttpExchange exchange) throws IOException {
        int status = "GET".equals(exchange.getRequestMethod())
                && "Bearer demo-reader-token".equals(exchange.getRequestHeaders().getFirst("Authorization"))
                ? 200 : 401;
        byte[] response = (status == 200 ? ORDER_JSON : "{\"error\":\"unauthorized\"}")
                .getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.length);
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }

    @Override
    public void close() {
        if (server != null) {
            server.stop(0);
        }
    }
}

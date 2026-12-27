package com.travelbook.api_gateway;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiGatewayRoutingTest {
    private static final HttpServer BACKEND = startBackend();
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @LocalServerPort
    private int gatewayPort;

    @DynamicPropertySource
    static void backendUri(DynamicPropertyRegistry registry) {
        String uri = "http://127.0.0.1:" + BACKEND.getAddress().getPort();
        registry.add("travelbook.services.auth-url", () -> uri);
        registry.add("travelbook.services.booking-url", () -> uri);
        registry.add("travelbook.services.flight-url", () -> uri);
        registry.add("travelbook.services.hotel-url", () -> uri);
        registry.add("travelbook.services.car-url", () -> uri);
        registry.add("travelbook.services.payment-url", () -> uri);
    }

    @AfterAll
    static void stopBackend() {
        BACKEND.stop(0);
    }

    @Test
    void forwardsGetPostPutAndDeleteToFlightService() throws Exception {
        assertForwarded("GET", "/api/flights", null);
        assertForwarded("POST", "/api/flights", "{}");
        assertForwarded("PUT", "/api/flights/test-id", "{}");
        assertForwarded("DELETE", "/api/flights/test-id", null);
        assertForwarded("GET", "/api/exchange-rates", null);
    }

    @Test
    void routesAnonymousLoginAndForwardsBearerTokenToAuth() throws Exception {
        assertForwarded("POST", "/api/auth/login", "{}");

        HttpResponse<String> response = send("GET", "/api/auth/me", null,
                "Authorization", "Bearer test-token");
        assertEquals(200, response.statusCode());
        assertEquals("GET /api/auth/me Bearer test-token", response.body());
    }

    @Test
    void proxiesFlightOpenApiAndServesSwaggerUi() throws Exception {
        for (String service : new String[] {
                "auth", "booking", "flight", "hotel", "car", "payment"
        }) {
            assertForwarded("GET", "/" + service + "/v3/api-docs", null, "GET /v3/api-docs");
        }

        HttpResponse<String> swaggerUi = send("GET", "/swagger-ui.html", null);
        assertTrue(swaggerUi.statusCode() >= 300 && swaggerUi.statusCode() < 400);
        assertTrue(swaggerUi.headers().firstValue("Location").isPresent());

        HttpResponse<String> swaggerConfig = send("GET", "/v3/api-docs/swagger-config", null);
        assertEquals(200, swaggerConfig.statusCode());
        for (String service : new String[] {
                "auth", "booking", "flight", "hotel", "car", "payment"
        }) {
            assertTrue(swaggerConfig.body().contains("/" + service + "/v3/api-docs"));
        }
    }

    private void assertForwarded(String method, String path, String body) throws Exception {
        assertForwarded(method, path, body, method + " " + path);
    }

    private void assertForwarded(String method, String path, String body, String expected) throws Exception {
        HttpResponse<String> response = send(method, path, body);
        assertEquals(200, response.statusCode());
        assertEquals(expected, response.body());
    }

    private HttpResponse<String> send(
            String method, String path, String body, String... headers) throws Exception {
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                URI.create("http://localhost:" + gatewayPort + path))
                .method(method, publisher);
        for (int index = 0; index < headers.length; index += 2) {
            builder.header(headers[index], headers[index + 1]);
        }
        HttpRequest request = builder.build();
        return HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static HttpServer startBackend() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/", exchange -> {
                String responseBody = exchange.getRequestMethod() + " "
                        + exchange.getRequestURI().getRawPath();
                String authorization = exchange.getRequestHeaders().getFirst("Authorization");
                if (authorization != null) {
                    responseBody += " " + authorization;
                }
                byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, response.length);
                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(response);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new ExceptionInInitializerError(exception);
        }
    }
}

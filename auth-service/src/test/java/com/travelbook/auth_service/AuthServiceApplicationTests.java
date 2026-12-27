package com.travelbook.auth_service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.travelbook.auth_service.entity.User;
import com.travelbook.auth_service.enums.Role;
import com.travelbook.auth_service.security.JwtService;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthServiceApplicationTests {
    private static final HttpClient HTTP_CLIENT = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JwtService jwtService;

    @Test
    void contextLoads() {
    }

    @Test
    void exposesOpenApiDocument() throws Exception {
        HttpResponse<String> response = send("GET", "/v3/api-docs", null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"openapi\""));
        assertTrue(response.body().contains("\"bearerAuth\""));
    }

    @Test
    void anonymousLoginReachesAuthServiceAndAllowsGatewayOrigin() throws Exception {
        String email = "swagger-" + UUID.randomUUID() + "@example.invalid";
        String body = "{\"email\":\"" + email + "\",\"password\":\"NotARealPassword123!\"}";

        HttpResponse<String> response = send("POST", "/api/auth/login", body,
                "Content-Type", "application/json",
                "Origin", "http://localhost:8080");

        assertEquals(401, response.statusCode());
        assertTrue(response.body().contains("Invalid email or password"));
        assertEquals("http://localhost:8080",
                response.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
    }

    @Test
    void protectedProfileRequiresValidJwt() throws Exception {
        assertEquals(401, send("GET", "/api/auth/me", null).statusCode());
        assertEquals(401, send("GET", "/api/auth/me", null,
                "Authorization", "Bearer invalid-token").statusCode());

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("not-persisted@example.invalid");
        user.setRole(Role.USER);
        String token = jwtService.generateToken(user);
        HttpResponse<String> validTokenResponse = send("GET", "/api/auth/me", null,
                "Authorization", "Bearer " + token);
        assertEquals(404, validTokenResponse.statusCode());
    }

    @Test
    void handlesGatewayCorsPreflight() throws Exception {
        HttpResponse<String> response = send("OPTIONS", "/api/auth/login", null,
                "Origin", "http://localhost:8080",
                "Access-Control-Request-Method", "POST",
                "Access-Control-Request-Headers", "content-type,authorization");

        assertEquals(200, response.statusCode());
        assertEquals("http://localhost:8080",
                response.headers().firstValue("Access-Control-Allow-Origin").orElse(null));
        assertTrue(response.headers().firstValue("Access-Control-Allow-Methods")
                .orElse("").contains("POST"));
        assertTrue(response.headers().firstValue("Access-Control-Allow-Headers")
                .orElse("").toLowerCase().contains("authorization"));
    }

    private HttpResponse<String> send(
            String method, String path, String body, String... headers) throws Exception {
        HttpRequest.BodyPublisher publisher = body == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body);
        HttpRequest.Builder builder = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + path))
                .method(method, publisher);
        for (int index = 0; index < headers.length; index += 2) {
            builder.header(headers[index], headers[index + 1]);
        }
        return HTTP_CLIENT.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}

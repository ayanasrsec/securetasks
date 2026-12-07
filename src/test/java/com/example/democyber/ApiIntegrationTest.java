package com.example.democyber;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

/** Starts the real application on a random port and exercises security end to end. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ApiIntegrationTest {

    // Generated on every run: no password is stored in the source code
    private static final String PASSWORD = "Pw-" + UUID.randomUUID();

    @Value("${local.server.port}")
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void securityAndOwnershipWorkEndToEnd() throws Exception {
        // 1. No token -> 401
        assertEquals(401, send("GET", "/api/tasks", null, null).statusCode());

        // 2. Register two users, a duplicate is refused
        assertEquals(201, register("alice").statusCode());
        assertEquals(201, register("bob").statusCode());
        assertEquals(409, register("alice").statusCode());

        // 3. Wrong password -> 401, right password -> token
        assertEquals(401, send("POST", "/api/auth/login", null, credentials("alice", "bad-password")).statusCode());
        String alice = login("alice");
        String bob = login("bob");

        // 4. Invalid input -> 400
        assertEquals(400, send("POST", "/api/tasks", alice, "{\"title\":\"\"}").statusCode());

        // 5. Alice creates a task and can read and search it
        HttpResponse<String> created = send("POST", "/api/tasks", alice,
                "{\"title\":\"Patch Spring Boot\",\"description\":\"CVE review\",\"done\":false}");
        assertEquals(201, created.statusCode());
        String id = find(created.body(), "\"id\"\\s*:\\s*(\\d+)");
        assertEquals(200, send("GET", "/api/tasks/" + id, alice, null).statusCode());
        assertTrue(send("GET", "/api/tasks?q=spring", alice, null).body().contains("Patch Spring Boot"));

        // 6. Bob cannot see, change or delete Alice's task (no IDOR)
        assertEquals(404, send("GET", "/api/tasks/" + id, bob, null).statusCode());
        assertEquals(404, send("PUT", "/api/tasks/" + id, bob, "{\"title\":\"hacked\"}").statusCode());
        assertEquals(404, send("DELETE", "/api/tasks/" + id, bob, null).statusCode());
        assertEquals("[]", send("GET", "/api/tasks", bob, null).body());

        // 7. A forged token is refused
        assertEquals(401, send("GET", "/api/tasks", "not.a.valid-token", null).statusCode());

        // 8. Alice deletes her task
        assertEquals(204, send("DELETE", "/api/tasks/" + id, alice, null).statusCode());
        assertEquals(404, send("GET", "/api/tasks/" + id, alice, null).statusCode());

        // 9. Prometheus endpoint exposes the custom security metric
        HttpResponse<String> metrics = send("GET", "/actuator/prometheus", null, null);
        assertEquals(200, metrics.statusCode());
        assertTrue(metrics.body().contains("login_failed_total"));
    }

    private HttpResponse<String> register(String username) throws Exception {
        return send("POST", "/api/auth/register", null, credentials(username, PASSWORD));
    }

    private String login(String username) throws Exception {
        HttpResponse<String> response = send("POST", "/api/auth/login", null, credentials(username, PASSWORD));
        assertEquals(200, response.statusCode());
        return find(response.body(), "\"token\"\\s*:\\s*\"([^\"]+)\"");
    }

    private static String credentials(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private HttpResponse<String> send(String method, String path, String token, String json) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        HttpRequest.BodyPublisher body = json == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json);
        return client.send(builder.method(method, body).build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String find(String text, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(text);
        assertTrue(matcher.find(), "Pattern not found in: " + text);
        return matcher.group(1);
    }
}
package com.example.democyber.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HomePageTest {

    @Value("${local.server.port}")
    private int port;

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void homePageIsPublicAndServedWithStrictCsp() throws Exception {
        HttpResponse<String> home = get("/");

        assertEquals(200, home.statusCode());
        assertTrue(home.body().contains("Habibi"));
        String csp = home.headers().firstValue("Content-Security-Policy").orElse("");
        assertTrue(csp.contains("script-src 'self'"), "CSP header missing or too open: " + csp);
        assertTrue(!csp.contains("unsafe-inline"), "CSP must not allow inline scripts");
    }

    @Test
    void pageAssetsArePublic() throws Exception {
        assertEquals(200, get("/style.css").statusCode());
        assertEquals(200, get("/app.js").statusCode());
    }

    @Test
    void apiStillRequiresLogin() throws Exception {
        assertEquals(401, get("/api/tasks").statusCode());
    }

    private HttpResponse<String> get(String path) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}

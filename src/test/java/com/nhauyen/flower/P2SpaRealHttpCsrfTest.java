package com.nhauyen.flower;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class P2SpaRealHttpCsrfTest {

    @LocalServerPort
    private int port;

    @Test
    void spaCookieCsrfAndSessionAuthFlowWorksOverRealHttp() throws Exception {
        CookieManager cookieManager = new CookieManager();
        cookieManager.setCookiePolicy(CookiePolicy.ACCEPT_ALL);

        HttpClient client = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .build();

        String baseUrl = "http://localhost:" + port;

        // 1. Initial GET emits XSRF-TOKEN cookie (with HttpOnly=false)
        HttpResponse<String> csrfRes = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/csrf")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, csrfRes.statusCode());

        String xsrfToken = cookieManager.getCookieStore().getCookies().stream()
                .filter(c -> "XSRF-TOKEN".equals(c.getName()))
                .map(HttpCookie::getValue)
                .findFirst()
                .orElse(null);
        assertNotNull(xsrfToken, "XSRF-TOKEN cookie must be emitted by Spa CsrfConfigurer");
        assertFalse(xsrfToken.isBlank());

        // 2. POST login without X-XSRF-TOKEN header is blocked (403)
        HttpResponse<String> noCsrfLogin = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/login"))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"admin\",\"password\":\"TestAdmin@123\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(403, noCsrfLogin.statusCode());

        // 3. POST login WITH X-XSRF-TOKEN header succeeds and establishes session cookie
        HttpResponse<String> loginRes = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/auth/login"))
                        .header("Content-Type", "application/json")
                        .header("X-XSRF-TOKEN", xsrfToken)
                        .POST(HttpRequest.BodyPublishers.ofString("{\"username\":\"admin\",\"password\":\"TestAdmin@123\"}"))
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, loginRes.statusCode());
        assertTrue(loginRes.body().contains("\"role\":\"ADMIN\""));

        // 4. Subsequent GET /api/admin/dashboard using the same session cookie succeeds
        HttpResponse<String> adminDash = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/api/admin/dashboard")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertEquals(200, adminDash.statusCode());
        assertTrue(adminDash.body().contains("\"productCount\""));
    }
}

package service;

import com.sun.net.httpserver.HttpServer;
import no.nav.oebs.api.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TokenServiceTest {

    private TokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new TokenService();
        tokenService.setStatus("");

        ReflectionTestUtils.setField(tokenService, "mainManagerUserName", "testuser");
        ReflectionTestUtils.setField(tokenService, "mainManagerPassword", "testpass");
        ReflectionTestUtils.setField(tokenService, "mainManagerGrantType", "password");
    }

    @AfterEach
    void tearDown() {
        tokenService.setStatus("");
    }

    @Test
    void genererToken_sendsUrlEncodedFormAndReturnsAccessTokenOnSuccess() throws Exception {
        HttpServer server = startTokenServer(200, "{\"access_token\":\"token-123\"}");
        try {
            ReflectionTestUtils.setField(tokenService, "mainManagerUrlToken", tokenUrl(server));

            String token = tokenService.genererToken();

            assertEquals("token-123", token);
            assertEquals("OK", tokenService.getStatus());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void genererToken_whenResponseIsNotOk_returnsBody() throws Exception {
        // 401 causes RestTemplate to throw before TokenService reaches the non-OK branch.
        // Use 201 to exercise the else-branch without triggering HttpClientErrorException.
        HttpServer server = startTokenServer(201, "unauthorized");
        try {
            ReflectionTestUtils.setField(tokenService, "mainManagerUrlToken", tokenUrl(server));

            String response = tokenService.genererToken();

            assertEquals("unauthorized", response);
            assertEquals("", tokenService.getStatus());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void genererToken_whenResponseBodyIsInvalidJson_throwsException() throws Exception {
        HttpServer server = startTokenServer(200, "not-json");
        try {
            ReflectionTestUtils.setField(tokenService, "mainManagerUrlToken", tokenUrl(server));

            assertThrows(Exception.class, () -> tokenService.genererToken());
            assertEquals("", tokenService.getStatus());
        } finally {
            server.stop(0);
        }
    }

    private static HttpServer startTokenServer(int statusCode, String responseBody) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/token", exchange -> {
            String contentType = exchange.getRequestHeaders().getFirst(HttpHeaders.CONTENT_TYPE);
            if (contentType == null
                    || !MediaType.APPLICATION_FORM_URLENCODED.equalsTypeAndSubtype(MediaType.parseMediaType(contentType))) {
                exchange.sendResponseHeaders(415, -1);
                exchange.close();
                return;
            }

            String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (Arrays.stream(form.split("&")).noneMatch("grant_type=password"::equals)) {
                exchange.sendResponseHeaders(400, -1);
                exchange.close();
                return;
            }

            byte[] response = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, response.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(response);
            }
        });
        server.start();
        return server;
    }

    private static String tokenUrl(HttpServer server) {
        return "http://localhost:" + server.getAddress().getPort() + "/token";
    }
}

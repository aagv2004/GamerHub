package cl.duoc.gamerhub.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.server.WebServer;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class BackendClientTest {
    private MockRestServiceServer server;
    private BackendClient client;

    @BeforeEach
    void setUp() {
        var context = mock(ServletWebServerApplicationContext.class);
        var webServer = mock(WebServer.class);
        when(context.getWebServer()).thenReturn(webServer);
        when(webServer.getPort()).thenReturn(8080);
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new BackendClient(builder, context);
    }

    @Test
    void rejectsLoginResponsesWithoutAToken() {
        server.expect(requestTo("http://127.0.0.1:8080/api/login"))
            .andExpect(method(HttpMethod.POST))
            .andRespond(withSuccess("{\"type\":\"Bearer\"}", MediaType.APPLICATION_JSON));

        assertThrows(AuthenticationServiceException.class, () ->
            client.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("ale@example.test", "password")));
        server.verify();
    }

    @Test
    void reportsAuthenticationServiceFailureOnBackendServerError() {
        server.expect(requestTo("http://127.0.0.1:8080/api/login"))
            .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThrows(AuthenticationServiceException.class, () ->
            client.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("ale@example.test", "password")));
        server.verify();
    }

    @Test
    void reportsAuthenticationServiceFailureWhenConnectionBreaks() {
        server.expect(requestTo("http://127.0.0.1:8080/api/login"))
            .andRespond(withException(new IOException("Sin conexión")));

        assertThrows(AuthenticationServiceException.class, () ->
            client.authenticate(UsernamePasswordAuthenticationToken.unauthenticated("ale@example.test", "password")));
        server.verify();
    }

    @Test
    void requestsEventDetailsWithTheSessionToken() {
        server.expect(requestTo("http://127.0.0.1:8080/api/eventos/42"))
            .andExpect(method(HttpMethod.GET))
            .andExpect(header("Authorization", "Bearer token-de-prueba"))
            .andRespond(withSuccess("""
                {"id":42,"title":"Nexo competitivo","featured":false}
                """, MediaType.APPLICATION_JSON));

        var detail = client.detail(42L, "token-de-prueba");

        assertEquals(42L, detail.id());
        assertEquals("Nexo competitivo", detail.title());
        server.verify();
    }
}

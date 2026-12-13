package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.security.JwtTokens;
import cl.duoc.gamerhub.service.EventCatalog;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GamerHubApiTest {
    @Test
    void rejectsOversizedCredentialsBeforeAuthentication() throws Exception {
        var config = mock(AuthenticationConfiguration.class);
        var manager = mock(AuthenticationManager.class);
        var tokens = mock(JwtTokens.class);
        when(config.getAuthenticationManager()).thenReturn(manager);
        var api = new GamerHubApi(config, tokens, mock(EventCatalog.class));

        var error = assertThrows(ResponseStatusException.class,
            () -> api.login(new GamerHubApi.Credentials("ale@example.test", "é".repeat(37))));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(manager, tokens);
    }
}

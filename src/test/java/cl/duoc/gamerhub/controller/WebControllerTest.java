package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.client.BackendClient;
import cl.duoc.gamerhub.data.PublicDemo;
import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.repository.EventRepository;
import cl.duoc.gamerhub.repository.SponsorshipRepository;
import cl.duoc.gamerhub.service.AccountService;
import cl.duoc.gamerhub.service.EventCatalog;
import cl.duoc.gamerhub.service.EventCommunity;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WebControllerTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final AccountService service = mock(AccountService.class);
    private final BackendClient backend = mock(BackendClient.class);
    private final EventCommunity community = mock(EventCommunity.class);
    private final WebController controller = new WebController(
        mock(EventRepository.class), accounts, service, mock(EventCatalog.class),
        backend, community, mock(PublicDemo.class), mock(SponsorshipRepository.class)
    );

    @Test
    void rejectsRegistrationWhenPasswordExceedsTheByteLimit() {
        var registration = new WebController.Registration("Ale", "ale@example.test", "é".repeat(37));
        var errors = new BeanPropertyBindingResult(registration, "registration");

        assertEquals("register", controller.register(registration, errors));
        assertEquals("length", errors.getFieldError("password").getCode());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsAnAvatarOutsideTheAllowedListBeforeWritingTheProfile() {
        var profile = new WebController.Profile("Ale", "", "fuera de lista", false);
        var errors = new BeanPropertyBindingResult(profile, "profile");

        assertEquals("profile", controller.profile(() -> "ale@example.test", profile, errors));
        assertEquals("invalid", errors.getFieldError("avatar").getCode());
        verifyNoInteractions(accounts);
    }

    @Test
    void expiredBackendSessionLogsOutAndReturnsToLogin() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated("ale@example.test", null, List.of());
        authentication.setDetails(new BackendClient.SessionToken("token-de-prueba"));
        var request = new MockHttpServletRequest();
        var session = request.getSession();
        when(backend.detail(42L, "token-de-prueba")).thenThrow(new HttpClientErrorException(HttpStatus.UNAUTHORIZED));

        assertEquals("redirect:/login", controller.detail(42L, 0, authentication, request, new ExtendedModelMap()));
        assertThrows(IllegalStateException.class, () -> session.getCreationTime());
        verifyNoInteractions(community);
    }

    @Test
    void preservesNotFoundWhenTheBackendCannotFindTheEvent() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated("ale@example.test", null, List.of());
        authentication.setDetails(new BackendClient.SessionToken("token-de-prueba"));
        when(backend.detail(42L, "token-de-prueba")).thenThrow(new HttpClientErrorException(HttpStatus.NOT_FOUND));

        var error = assertThrows(ResponseStatusException.class, () ->
            controller.detail(42L, 0, authentication, new MockHttpServletRequest(), new ExtendedModelMap()));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(community);
    }

    @Test
    void reportsServiceUnavailableWhenTheBackendCannotBeReached() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated("ale@example.test", null, List.of());
        authentication.setDetails(new BackendClient.SessionToken("token-de-prueba"));
        when(backend.detail(42L, "token-de-prueba")).thenThrow(new ResourceAccessException("Sin conexión"));

        var error = assertThrows(ResponseStatusException.class, () ->
            controller.detail(42L, 0, authentication, new MockHttpServletRequest(), new ExtendedModelMap()));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        verifyNoInteractions(community);
    }
}

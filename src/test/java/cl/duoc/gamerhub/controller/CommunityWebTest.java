package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.service.EventCommunity;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.security.Principal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommunityWebTest {
    private final EventCommunity community = mock(EventCommunity.class);
    private final CommunityWeb controller = new CommunityWeb(community);
    private final Principal account = () -> "ale@example.test";
    private final RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

    @Test
    void successfulCommentDeletionConfirmsTheActionAndReturnsToTheEvent() {
        assertEquals("redirect:/eventos/42", controller.deleteComment(42L, 7L, account, redirect));
        verify(community).deleteComment(42L, 7L, account.getName());
        assertEquals("Comentario eliminado.", redirect.getFlashAttributes().get("success"));
    }

    @Test
    void successfulMediaDeletionConfirmsTheActionAndReturnsToTheEvent() {
        assertEquals("redirect:/eventos/42", controller.deleteMedia(42L, 8L, account, redirect));
        verify(community).deleteMedia(42L, 8L, account.getName());
        assertEquals("Archivo eliminado.", redirect.getFlashAttributes().get("success"));
    }

    @Test
    void displaysValidationErrorsAfterReturningToTheEvent() {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Escribe un comentario."))
            .when(community).comment(42L, account.getName(), "");

        assertEquals("redirect:/eventos/42", controller.comment(42L, "", account, redirect));
        assertEquals("Escribe un comentario.", redirect.getFlashAttributes().get("error"));
        assertFalse(redirect.getFlashAttributes().containsKey("success"));
    }

    @Test
    void preservesTheServiceStatusWhenAnActionIsForbidden() {
        doThrow(new ResponseStatusException(HttpStatus.FORBIDDEN))
            .when(community).deleteComment(42L, 7L, account.getName());

        var error = assertThrows(ResponseStatusException.class, () ->
            controller.deleteComment(42L, 7L, account, redirect));

        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        assertTrue(redirect.getFlashAttributes().isEmpty());
    }

    @Test
    void reportsTheFileSizeLimitInPlainText() {
        var response = controller.tooLarge();

        assertEquals(413, response.getStatusCode().value());
        assertEquals(MediaType.TEXT_PLAIN, response.getHeaders().getContentType());
        assertTrue(response.getBody().contains("6 MB"));
    }
}

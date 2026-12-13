package cl.duoc.gamerhub.service;

import cl.duoc.gamerhub.repository.*;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventCommunityTest {
    @Test
    void rejectsBlankCommentsBeforePersistence() {
        var comments = mock(EventCommentRepository.class);
        var community = new EventCommunity(mock(EventRepository.class), mock(AccountRepository.class),
            mock(EventMediaRepository.class), comments, mock(EventRatingRepository.class),
            mock(EventShareRepository.class), mock(EntityManager.class), "http://localhost");

        var error = assertThrows(ResponseStatusException.class,
            () -> community.comment(3L, "ale@example.test", "   "));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verifyNoInteractions(comments);
    }
}

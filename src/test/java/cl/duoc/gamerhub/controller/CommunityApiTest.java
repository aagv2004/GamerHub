package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.service.EventCommunity;
import org.springframework.http.HttpStatus;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommunityApiTest {
    @Test
    void returnsCreatedCommentId() {
        var community = mock(EventCommunity.class);
        when(community.comment(42L, "ale@example.test", "Buen torneo")).thenReturn(7L);

        var response = new CommunityApi(community)
            .comment(42L, new CommunityApi.Comment("Buen torneo"), () -> "ale@example.test");

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(Map.of("id", 7L), response.getBody());
    }
}

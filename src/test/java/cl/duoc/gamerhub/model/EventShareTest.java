package cl.duoc.gamerhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventShareTest {
    @Test
    void retainsEventAuthorAndPublicationTime() {
        var event = new Event();
        var author = new Account("Ale", "ale@example.test", "hash");
        var share = new EventShare(event, author, "sitio");

        assertSame(event, share.getEvent());
        assertSame(author, share.getAuthor());
        assertNotNull(share.getCreatedAt());
    }
}

package cl.duoc.gamerhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventCommentTest {
    @Test
    void retainsAuthorEventAndText() {
        var event = new Event();
        var author = new Account("Ale", "ale@example.test", "hash");
        var comment = new EventComment(event, author, "Nos vemos en la final");

        assertSame(event, comment.getEvent());
        assertSame(author, comment.getAuthor());
        assertEquals("Nos vemos en la final", comment.getBody());
        assertNotNull(comment.getCreatedAt());
    }
}

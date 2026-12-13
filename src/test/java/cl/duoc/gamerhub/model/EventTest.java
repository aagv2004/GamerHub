package cl.duoc.gamerhub.model;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventTest {
    @Test
    void retainsOwnerAndEventDetails() {
        var owner = new Account("Ale", "ale@example.test", "hash");
        var event = new Event("Torneo", "Esports", "Caldera", "Centro", LocalDate.of(2027, 1, 1),
            "15:00", "Final", "Club", "", "", true);
        event.setOwner(owner);

        assertSame(owner, event.getOwner());
        assertEquals("Caldera", event.getLocation());
        assertTrue(event.isFeatured());
    }
}

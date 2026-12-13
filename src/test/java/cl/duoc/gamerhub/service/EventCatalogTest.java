package cl.duoc.gamerhub.service;

import cl.duoc.gamerhub.model.Event;
import cl.duoc.gamerhub.repository.EventRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventCatalogTest {
    @Test
    void filtersAndSortsSearchResults() {
        var events = mock(EventRepository.class);
        var next = new Event("Torneo norte", "Esports", "Caldera", "Centro", LocalDate.of(2027, 1, 2),
            "15:00", "", "", "", "", false);
        var first = new Event("Torneo sur", "Esports", "Caldera", "Centro", LocalDate.of(2027, 1, 1),
            "15:00", "", "", "", "", false);
        var unrelated = new Event("Feria indie", "Indie", "Caldera", "Centro", LocalDate.of(2027, 1, 1),
            "15:00", "", "", "", "", false);
        when(events.findAll()).thenReturn(List.of(next, unrelated, first));

        assertEquals(List.of(first, next), new EventCatalog(events).search("Esports", " caldera ", "", "TORNEO"));
    }
}

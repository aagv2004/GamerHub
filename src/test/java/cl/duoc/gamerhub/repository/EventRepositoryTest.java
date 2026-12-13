package cl.duoc.gamerhub.repository;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EventRepositoryTest extends RepositoryTestSupport {
    @Test
    void loadsSavedEventById() {
        var event = event("Fecha de liga");

        assertEquals("Fecha de liga", events.findById(event.getId()).orElseThrow().getTitle());
    }
}

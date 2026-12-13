package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventMedia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.*;

class EventMediaRepositoryTest extends RepositoryTestSupport {
    @Autowired EventMediaRepository repository;

    @Test
    void returnsMediaSummaryOnlyForTheRequestedEvent() {
        var event = event("Galería");
        var other = event("Otra galería");
        var photo = repository.save(new EventMedia(event, "Final", "image/png", new byte[]{1}));
        repository.save(new EventMedia(other, "Otra sesión", "image/png", new byte[]{2}));

        var summaries = repository.summaries(event.getId());

        assertEquals(1, summaries.size());
        assertEquals(photo.getId(), summaries.get(0).getId());
        assertEquals("Final", summaries.get(0).getCaption());
        assertEquals("image/png", summaries.get(0).getContentType());
    }
}

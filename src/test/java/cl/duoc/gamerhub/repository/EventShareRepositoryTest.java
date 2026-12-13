package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventShare;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;

class EventShareRepositoryTest extends RepositoryTestSupport {
    @Autowired EventShareRepository repository;

    @Test
    void filtersTheFeedByChannelAndAllowsLookupByAuthor() {
        var event = event("Comunidad");
        var author = account("share@example.test");
        repository.save(new EventShare(event, author, "sitio"));
        repository.save(new EventShare(event, author, "whatsapp"));

        assertTrue(repository.existsByEventIdAndAuthorIdAndChannel(event.getId(), author.getId(), "sitio"));
        assertFalse(repository.existsByEventIdAndAuthorIdAndChannel(event.getId(), author.getId(), "x"));
        var feed = repository.findByChannelOrderByCreatedAtDescIdDesc("sitio", PageRequest.of(0, 10));
        assertEquals(1, feed.size());
        assertEquals(event.getId(), feed.get(0).getEvent().getId());
    }
}

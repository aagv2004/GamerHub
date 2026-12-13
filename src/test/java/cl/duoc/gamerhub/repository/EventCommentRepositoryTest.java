package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventComment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import static org.junit.jupiter.api.Assertions.*;

class EventCommentRepositoryTest extends RepositoryTestSupport {
    @Autowired EventCommentRepository repository;

    @Test
    void returnsLatestCommentForTheRequestedEvent() {
        var event = event("Competencia");
        var author = account("comment@example.test");
        var other = event("Otro evento");
        var first = new EventComment(event, author, "Primero");
        var second = new EventComment(event, author, "Segundo");
        var unrelated = new EventComment(other, author, "Fuera del evento");
        first.approve();
        second.approve();
        unrelated.approve();
        repository.save(first);
        repository.save(second);
        repository.save(unrelated);
        repository.save(new EventComment(event, author, "Pendiente"));

        var page = repository.findByEventIdAndApprovedTrueOrderByCreatedAtDescIdDesc(event.getId(), PageRequest.of(0, 1));

        assertEquals(1, page.size());
        assertEquals("Segundo", page.get(0).getBody());
        assertEquals(2L, repository.countByEventIdAndApprovedTrue(event.getId()));
    }
}

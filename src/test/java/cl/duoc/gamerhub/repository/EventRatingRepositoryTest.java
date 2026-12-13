package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventRating;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.*;

class EventRatingRepositoryTest extends RepositoryTestSupport {
    @Autowired EventRatingRepository repository;

    @Test
    void averagesRatingsOnlyForTheRequestedEvent() {
        var event = event("Encuentro");
        var other = event("Otro encuentro");
        var first = account("first-rating@example.test");
        var second = account("second-rating@example.test");
        repository.save(new EventRating(event, first, 2));
        repository.save(new EventRating(event, second, 5));
        repository.save(new EventRating(other, first, 1));

        assertEquals(3.5, repository.average(event.getId()));
        assertEquals(2, repository.findByEventIdAndAuthorId(event.getId(), first.getId()).orElseThrow().getScore());
    }
}

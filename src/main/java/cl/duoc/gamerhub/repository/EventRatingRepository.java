package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

public interface EventRatingRepository extends JpaRepository<EventRating, Long> {
    Optional<EventRating> findByEventIdAndAuthorId(Long eventId, Long authorId);
    long countByEventId(Long eventId);
    @Query("select coalesce(avg(r.score), 0) from EventRating r where r.event.id = :eventId")
    double average(Long eventId);
}

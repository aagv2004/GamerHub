package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventMedia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface EventMediaRepository extends JpaRepository<EventMedia, Long> {
    interface Summary {
        Long getId();
        String getCaption();
        String getContentType();
    }
    @Query("select m.id as id, m.caption as caption, m.contentType as contentType from EventMedia m where m.event.id = :eventId order by m.id")
    List<Summary> summaries(Long eventId);
    long countByEventId(Long eventId);
}

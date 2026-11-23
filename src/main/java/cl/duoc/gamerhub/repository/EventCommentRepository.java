package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventComment;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventCommentRepository extends JpaRepository<EventComment, Long> {
    @EntityGraph(attributePaths = "author")
    List<EventComment> findByEventIdOrderByCreatedAtDescIdDesc(Long eventId, Pageable pageable);
    long countByEventId(Long eventId);
}

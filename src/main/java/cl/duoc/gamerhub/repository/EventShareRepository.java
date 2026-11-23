package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventShare;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventShareRepository extends JpaRepository<EventShare, Long> {
    boolean existsByEventIdAndAuthorIdAndChannel(Long eventId, Long authorId, String channel);
    @EntityGraph(attributePaths = {"event", "author"})
    List<EventShare> findByChannelOrderByCreatedAtDescIdDesc(String channel, Pageable pageable);
}

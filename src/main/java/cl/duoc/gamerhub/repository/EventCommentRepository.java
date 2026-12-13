package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.EventComment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EventCommentRepository extends JpaRepository<EventComment, Long> {
    @EntityGraph(attributePaths = "author")
    List<EventComment> findByEventIdAndApprovedTrueOrderByCreatedAtDescIdDesc(Long eventId, Pageable pageable);
    long countByEventIdAndApprovedTrue(Long eventId);

    @EntityGraph(attributePaths = {"author", "event"})
    Page<EventComment> findAllByOrderByApprovedAscCreatedAtDescIdDesc(Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select comment from EventComment comment where comment.id = :id")
    Optional<EventComment> findForUpdate(@Param("id") Long id);
}

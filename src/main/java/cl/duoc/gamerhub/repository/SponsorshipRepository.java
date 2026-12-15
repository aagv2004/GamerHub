package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.Sponsorship;
import cl.duoc.gamerhub.model.Sponsorship.Placement;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SponsorshipRepository extends JpaRepository<Sponsorship, Long> {
    @EntityGraph(attributePaths = "event")
    List<Sponsorship> findByAccountEmailOrderById(String email);
    Optional<Sponsorship> findByIdAndAccountEmail(long id, String email);
    List<Sponsorship> findTop12ByPlacementAndAccountEnabledTrueOrderByIdDesc(Placement placement);
    List<Sponsorship> findTop12ByEventIdAndAccountEnabledTrueOrderByIdDesc(long eventId);
}

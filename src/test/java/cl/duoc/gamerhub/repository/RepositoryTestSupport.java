package cl.duoc.gamerhub.repository;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.model.Event;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:repository-tests",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
abstract class RepositoryTestSupport {
    @Autowired AccountRepository accounts;
    @Autowired EventRepository events;

    Account account(String email) {
        return accounts.save(new Account("Jugador", email, "fixture-hash"));
    }

    Event event(String title) {
        return events.save(new Event(title, "Esports", "Caldera", "Centro",
            LocalDate.of(2027, 1, 1), "15:00", "", "", "", "", false));
    }
}

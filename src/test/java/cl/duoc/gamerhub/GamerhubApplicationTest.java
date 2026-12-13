package cl.duoc.gamerhub;

import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;
import org.junit.jupiter.api.Test;

class GamerhubApplicationTest {
    @Test
    void startsSpringUsingTheApplicationClass() {
        String[] args = {"--spring.main.banner-mode=off"};
        try (var spring = Mockito.mockStatic(SpringApplication.class)) {
            GamerhubApplication.main(args);

            spring.verify(() -> SpringApplication.run(GamerhubApplication.class, args));
        }
    }
}

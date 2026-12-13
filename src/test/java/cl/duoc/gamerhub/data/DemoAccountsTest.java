package cl.duoc.gamerhub.data;

import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.service.AccountService;
import org.springframework.mock.env.MockEnvironment;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class DemoAccountsTest {
    @Test
    void addsOnlyMissingDemoAccounts() {
        var accounts = mock(AccountRepository.class);
        var service = mock(AccountService.class);
        var environment = new MockEnvironment().withProperty("DEMO_PASSWORD", "fixture-password");
        when(accounts.existsByEmail("player1@gamerhub.test")).thenReturn(true);

        new DemoAccounts(service, accounts, environment).run();

        verify(service).register("player2", "player2@gamerhub.test", "fixture-password");
        verify(service).register("player3", "player3@gamerhub.test", "fixture-password");
        verifyNoMoreInteractions(service);
    }
}

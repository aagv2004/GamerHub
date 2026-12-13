package cl.duoc.gamerhub.data;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.service.AccountService;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PublicDemoTest {
    @Test
    void rotatesExistingDemoCredentials() {
        var accounts = mock(AccountRepository.class);
        var account = new Account("Demo", "demo@gamerhub.test", "old-hash");
        var encoder = mock(PasswordEncoder.class);
        when(accounts.existsByEmail(account.getEmail())).thenReturn(true);
        when(accounts.findByEmail(account.getEmail())).thenReturn(Optional.of(account));
        when(encoder.encode(anyString())).thenReturn("updated-hash");
        var demo = new PublicDemo(accounts, mock(AccountService.class), encoder);

        demo.run();

        assertEquals("updated-hash", account.getPassword());
        verify(accounts).save(account);
    }
}

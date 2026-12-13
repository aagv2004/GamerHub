package cl.duoc.gamerhub.service;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.repository.AccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AccountServiceTest {
    @Test
    void normalizesEmailAndRejectsDuplicateBeforeEncoding() {
        var accounts = mock(AccountRepository.class);
        var encoder = mock(PasswordEncoder.class);
        when(encoder.encode("fixture-password")).thenReturn("encoded-password");
        var service = new AccountService(accounts, encoder);

        service.register(" Ale ", " ALE@example.test ", "fixture-password");
        verify(accounts).save(argThat((Account account) -> "Ale".equals(account.getName())
            && "ale@example.test".equals(account.getEmail()) && "encoded-password".equals(account.getPassword())));

        when(accounts.existsByEmail("ale@example.test")).thenReturn(true);
        assertThrows(IllegalArgumentException.class,
            () -> service.register("Otro", " ALE@example.test ", "fixture-password"));
        verify(encoder).encode("fixture-password");
    }
}

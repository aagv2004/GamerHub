package cl.duoc.gamerhub.security;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.repository.AccountRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityConfigTest {
    @Test
    void loadsRegisteredAccountWithUserRole() {
        var accounts = mock(AccountRepository.class);
        when(accounts.findByEmail("ale@example.test"))
            .thenReturn(Optional.of(new Account("Ale", "ale@example.test", "fixture-hash")));

        var user = new SecurityConfig().userDetailsService(accounts).loadUserByUsername("ale@example.test");

        assertEquals("ale@example.test", user.getUsername());
        assertEquals("fixture-hash", user.getPassword());
        assertTrue(user.getAuthorities().stream().anyMatch(role -> role.getAuthority().equals("ROLE_USER")));
    }
}

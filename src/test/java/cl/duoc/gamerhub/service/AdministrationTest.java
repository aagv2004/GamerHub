package cl.duoc.gamerhub.service;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.repository.EventCommentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdministrationTest {
    private final AccountRepository accounts = mock(AccountRepository.class);
    private final EventCommentRepository comments = mock(EventCommentRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);

    @Test
    void leavesTheDatabaseUntouchedWithoutAnInitialPassword() {
        new Administration(accounts, comments, encoder, "").run(null);

        verifyNoInteractions(accounts, comments, encoder);
    }

    @Test
    void keepsAnExistingPrimaryAdministratorPassword() {
        var account = new Account("Administración", Account.PRIMARY_ADMIN_EMAIL, "existing-hash");
        account.updateAccess(true, true);
        when(accounts.findByEmail(Account.PRIMARY_ADMIN_EMAIL)).thenReturn(Optional.of(account));

        new Administration(accounts, comments, encoder, "initial-fixture-password").run(null);

        verifyNoInteractions(encoder);
        assertEquals("existing-hash", account.getPassword());
    }

    @Test
    void neverPromotesAnExistingOrdinaryAccountDuringStartup() {
        var account = new Account("Cuenta anterior", Account.PRIMARY_ADMIN_EMAIL, "existing-hash");
        when(accounts.findByEmail(Account.PRIMARY_ADMIN_EMAIL)).thenReturn(Optional.of(account));

        assertThrows(IllegalStateException.class,
            () -> new Administration(accounts, comments, encoder, "initial-fixture-password").run(null));
        assertFalse(account.isAdministrator());
    }

    @Test
    void rejectsAnInitialPasswordThatIsTooShort() {
        assertThrows(IllegalArgumentException.class,
            () -> new Administration(accounts, comments, encoder, "short").run(null));
        verifyNoInteractions(encoder);
    }

    @Test
    void protectsTheDemoAndPrimaryAccountsFromAccessChanges() {
        var primary = new Account("Administración", Account.PRIMARY_ADMIN_EMAIL, "hash");
        var demo = new Account("Demo", "demo@gamerhub.test", "hash");
        var administration = new Administration(accounts, comments, encoder, "");
        when(accounts.findById(1L)).thenReturn(Optional.of(primary));
        when(accounts.findById(2L)).thenReturn(Optional.of(demo));

        for (long id : new long[]{1, 2}) {
            var error = assertThrows(ResponseStatusException.class,
                () -> administration.updateAccess(id, "moderator@example.test", true, false));
            assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        }
    }
}

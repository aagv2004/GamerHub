package cl.duoc.gamerhub.repository;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountRepositoryTest extends RepositoryTestSupport {
    @Test
    void findsSavedAccountByEmail() {
        var saved = account("lookup@example.test");

        assertEquals(saved.getId(), accounts.findByEmail("lookup@example.test").orElseThrow().getId());
        assertFalse(accounts.existsByEmail("missing@example.test"));
    }
}

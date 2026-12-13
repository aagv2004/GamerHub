package cl.duoc.gamerhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AccountTest {
    @Test
    void updatesProfileAndPassword() {
        var account = new Account("Ale", "ale@example.test", "old-hash");
        account.updateProfile("Jugador", "LoL", "avatar", true);
        account.updatePassword("new-hash");

        assertAll(() -> assertEquals("Jugador", account.getNickname()),
            () -> assertEquals("LoL", account.getGames()),
            () -> assertEquals("avatar", account.getAvatar()),
            () -> assertTrue(account.isNotifications()),
            () -> assertEquals("new-hash", account.getPassword()));
    }
}

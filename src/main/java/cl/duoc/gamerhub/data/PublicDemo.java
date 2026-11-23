package cl.duoc.gamerhub.data;

import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.service.AccountService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class PublicDemo implements CommandLineRunner {
    private static final String EMAIL = "demo@gamerhub.test";
    private static final SecureRandom RANDOM = new SecureRandom();
    private String password;
    private final AccountRepository accounts;
    private final AccountService service;
    private final PasswordEncoder encoder;

    public PublicDemo(AccountRepository accounts, AccountService service, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.service = service;
        this.encoder = encoder;
    }

    public record Credentials(String email, String password) {}

    @Override
    public void run(String... args) {
        byte[] random = new byte[18];
        RANDOM.nextBytes(random);
        password = "Demo-" + Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        if (!accounts.existsByEmail(EMAIL)) {
            service.register("Explorador demo", EMAIL, password);
        } else {
            var account = accounts.findByEmail(EMAIL).orElseThrow();
            account.updatePassword(encoder.encode(password));
            accounts.save(account);
        }
    }

    public Credentials credentials() {
        return accounts.findByEmail(EMAIL)
            .filter(account -> password != null && encoder.matches(password, account.getPassword()))
            .map(account -> new Credentials(EMAIL, password))
            .orElse(null);
    }
}

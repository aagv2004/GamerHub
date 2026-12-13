package cl.duoc.gamerhub.service;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.model.EventComment;
import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.repository.EventCommentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;

@Service
public class Administration implements ApplicationRunner {
    private final AccountRepository accounts;
    private final EventCommentRepository comments;
    private final PasswordEncoder encoder;
    private final String initialPassword;

    public Administration(AccountRepository accounts, EventCommentRepository comments, PasswordEncoder encoder,
                          @Value("${ADMIN_PASSWORD:}") String initialPassword) {
        this.accounts = accounts;
        this.comments = comments;
        this.encoder = encoder;
        this.initialPassword = initialPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (initialPassword.isBlank()) return;
        var existing = accounts.findByEmail(Account.PRIMARY_ADMIN_EMAIL);
        if (existing.isPresent()) {
            if (!existing.get().isAdministrator() || !existing.get().isEnabled()) {
                throw new IllegalStateException("La cuenta reservada existe sin acceso de administrador activo.");
            }
            return;
        }
        if (initialPassword.length() < 12 || initialPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("ADMIN_PASSWORD requiere al menos 12 caracteres y hasta 72 bytes UTF-8.");
        }
        var account = new Account("Administración", Account.PRIMARY_ADMIN_EMAIL, encoder.encode(initialPassword));
        account.updateAccess(true, true);
        accounts.save(account);
    }

    public Page<Account> users(int page) {
        return accounts.findAll(PageRequest.of(page, 20, Sort.by("email")));
    }

    public Page<EventComment> comments(int page) {
        return comments.findAllByOrderByApprovedAscCreatedAtDescIdDesc(PageRequest.of(page, 20));
    }

    public boolean canEdit(Account account, String actor) {
        String email = account.getEmail();
        return !email.equals(actor) && !email.equals(Account.PRIMARY_ADMIN_EMAIL) && !email.equals("demo@gamerhub.test");
    }

    @Transactional
    public void updateAccess(long id, String actor, boolean administrator, boolean enabled) {
        var account = accounts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (!canEdit(account, actor)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        account.updateAccess(administrator, enabled);
    }

    @Transactional
    public void moderate(long id, boolean approve) {
        var comment = comments.findForUpdate(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (approve) {
            comment.approve();
        } else {
            comments.delete(comment);
        }
    }
}

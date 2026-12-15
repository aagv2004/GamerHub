package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.model.Account;
import cl.duoc.gamerhub.model.Sponsorship;
import cl.duoc.gamerhub.model.Sponsorship.Placement;
import cl.duoc.gamerhub.repository.AccountRepository;
import cl.duoc.gamerhub.repository.EventRepository;
import cl.duoc.gamerhub.repository.SponsorshipRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@Controller
public class CompanyWeb {
    private final AccountRepository accounts;
    private final EventRepository events;
    private final SponsorshipRepository sponsorships;

    public CompanyWeb(AccountRepository accounts, EventRepository events, SponsorshipRepository sponsorships) {
        this.accounts = accounts;
        this.events = events;
        this.sponsorships = sponsorships;
    }

    public record Ad(@NotBlank @Size(max = 80) String brand,
                     @NotBlank @Size(max = 240) String message,
                     @NotNull Placement placement, Long eventId) {}

    @GetMapping("/empresa")
    String panel(Principal principal, Model model) {
        company(principal);
        model.addAttribute("ad", new Ad("", "", Placement.HOME, null));
        return panelData(principal, model);
    }

    @GetMapping("/empresa/{id}")
    String edit(@PathVariable long id, Principal principal, Model model) {
        company(principal);
        var ad = owned(id, principal);
        model.addAttribute("editId", id);
        model.addAttribute("ad", new Ad(ad.getBrand(), ad.getMessage(), ad.getPlacement(),
            ad.getEvent() == null ? null : ad.getEvent().getId()));
        return panelData(principal, model);
    }

    @PostMapping({"/empresa", "/empresa/{id}"})
    String save(@PathVariable(required = false) Long id, Principal principal,
                @Valid @ModelAttribute("ad") Ad form, BindingResult errors, Model model) {
        var account = company(principal);
        var ad = id == null ? new Sponsorship(account) : owned(id, principal);
        var event = form.eventId() == null ? null : events.findById(form.eventId()).orElse(null);
        if ((form.placement() == Placement.EVENT || form.eventId() != null) && event == null) {
            errors.rejectValue("eventId", "required", "Selecciona un evento válido.");
        }
        if (errors.hasErrors()) {
            model.addAttribute("editId", id);
            return panelData(principal, model);
        }
        ad.update(form.brand(), form.message(), form.placement(), event);
        sponsorships.save(ad);
        return "redirect:/empresa";
    }

    @PostMapping("/empresa/{id}/eliminar")
    String remove(@PathVariable long id, Principal principal) {
        company(principal);
        sponsorships.delete(owned(id, principal));
        return "redirect:/empresa";
    }

    private Account company(Principal principal) {
        return accounts.findByEmail(principal.getName()).filter(Account::isCompany)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
    }

    private Sponsorship owned(long id, Principal principal) {
        return sponsorships.findByIdAndAccountEmail(id, principal.getName())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String panelData(Principal principal, Model model) {
        model.addAttribute("signedIn", true);
        model.addAttribute("ads", sponsorships.findByAccountEmailOrderById(principal.getName()));
        model.addAttribute("events", events.findAll());
        return "company";
    }
}

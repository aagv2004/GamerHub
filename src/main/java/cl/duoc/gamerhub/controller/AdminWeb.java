package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.service.Administration;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequestMapping("/admin")
public class AdminWeb {
    private final Administration administration;

    public AdminWeb(Administration administration) {
        this.administration = administration;
    }

    @GetMapping
    String dashboard(@RequestParam(defaultValue = "0") int usersPage,
                     @RequestParam(defaultValue = "0") int commentsPage, Principal actor, Model model) {
        if (usersPage < 0 || commentsPage < 0 || usersPage > 10000 || commentsPage > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Página inválida.");
        }
        var users = administration.users(usersPage);
        model.addAttribute("users", users);
        model.addAttribute("editableUsers", users.stream().filter(user -> administration.canEdit(user, actor.getName()))
            .map(user -> user.getId()).toList());
        model.addAttribute("comments", administration.comments(commentsPage));
        model.addAttribute("signedIn", true);
        return "admin";
    }

    @PostMapping("/usuarios/{id}")
    String updateUser(@PathVariable long id, @RequestParam(defaultValue = "false") boolean administrator,
                      @RequestParam(defaultValue = "false") boolean enabled, Principal actor, RedirectAttributes redirect) {
        administration.updateAccess(id, actor.getName(), administrator, enabled);
        redirect.addFlashAttribute("success", "Acceso de la cuenta actualizado.");
        return "redirect:/admin";
    }

    @PostMapping("/comentarios/{id}")
    String moderate(@PathVariable long id, @RequestParam boolean approve, RedirectAttributes redirect) {
        administration.moderate(id, approve);
        redirect.addFlashAttribute("success", approve ? "Comentario aprobado." : "Comentario retirado.");
        return "redirect:/admin";
    }
}

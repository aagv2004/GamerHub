package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.service.EventCommunity;
import jakarta.validation.Valid;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;

@Controller
public class CommunityWeb {
    private final EventCommunity community;

    public CommunityWeb(EventCommunity community) { this.community = community; }
    @ModelAttribute("signedIn") boolean signedIn(Principal principal) { return principal != null; }

    @GetMapping("/eventos/nuevo")
    String form(Model model) {
        model.addAttribute("publication", new EventCommunity.Publication("", "Esports", "", "", null, null, "", "", "", ""));
        return "event-form";
    }

    @PostMapping("/eventos/nuevo")
    String publish(@Valid @ModelAttribute("publication") EventCommunity.Publication form,
                   BindingResult result, Principal principal, RedirectAttributes redirect) {
        if (result.hasErrors()) return "event-form";
        Long id = community.publish(form, principal.getName());
        redirect.addFlashAttribute("success", "El evento ya está publicado. Ahora puedes agregar fotos o videos.");
        return "redirect:/eventos/" + id;
    }

    @GetMapping("/comunidad")
    String feed(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("shares", community.feed(page));
        model.addAttribute("page", page);
        return "community";
    }

    @PostMapping("/eventos/{id}/comentarios")
    String comment(@PathVariable Long id, @RequestParam String body, Principal principal, RedirectAttributes redirect) {
        return action(id, redirect, "Comentario enviado a moderación.", () -> community.comment(id, principal.getName(), body));
    }

    @PostMapping("/eventos/{id}/comentarios/{commentId}/eliminar")
    String deleteComment(@PathVariable Long id, @PathVariable Long commentId, Principal principal, RedirectAttributes redirect) {
        return action(id, redirect, "Comentario eliminado.", () -> community.deleteComment(id, commentId, principal.getName()));
    }

    @PostMapping("/eventos/{id}/valoracion")
    String rate(@PathVariable Long id, @RequestParam int score, Principal principal, RedirectAttributes redirect) {
        return action(id, redirect, "Tu valoración se guardó.", () -> community.rate(id, principal.getName(), score));
    }

    @PostMapping("/eventos/{id}/media")
    String upload(@PathVariable Long id, @RequestParam String caption, @RequestParam MultipartFile file,
                  Principal principal, RedirectAttributes redirect) {
        return action(id, redirect, "Archivo agregado a la galería.", () -> community.upload(id, principal.getName(), caption, file));
    }

    @GetMapping("/eventos/{id}/media/{mediaId}")
    ResponseEntity<ByteArrayResource> content(@PathVariable Long id, @PathVariable Long mediaId) {
        return CommunityApi.mediaResponse(community.content(id, mediaId));
    }

    @PostMapping("/eventos/{id}/media/{mediaId}/eliminar")
    String deleteMedia(@PathVariable Long id, @PathVariable Long mediaId, Principal principal, RedirectAttributes redirect) {
        return action(id, redirect, "Archivo eliminado.", () -> community.deleteMedia(id, mediaId, principal.getName()));
    }

    @PostMapping("/eventos/{id}/compartir")
    String share(@PathVariable Long id, @RequestParam String channel, Principal principal, RedirectAttributes redirect) {
        String url = community.share(id, principal.getName(), channel);
        if (channel.equals("sitio")) redirect.addFlashAttribute("success", "Tu evento se compartió en la comunidad.");
        return "redirect:" + url;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<String> tooLarge() {
        return ResponseEntity.status(413).contentType(org.springframework.http.MediaType.TEXT_PLAIN)
            .body("El archivo supera los 6 MB permitidos. Vuelve al evento y selecciona uno más pequeño.");
    }

    private String action(Long id, RedirectAttributes redirect, String success, Runnable operation) {
        try {
            operation.run();
            redirect.addFlashAttribute("success", success);
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode().value() != 400) throw exception;
            redirect.addFlashAttribute("error", exception.getReason());
        }
        return "redirect:/eventos/" + id;
    }
}

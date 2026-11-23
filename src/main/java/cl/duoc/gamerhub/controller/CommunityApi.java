package cl.duoc.gamerhub.controller;

import cl.duoc.gamerhub.service.EventCommunity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CommunityApi {
    private final EventCommunity community;

    public CommunityApi(EventCommunity community) { this.community = community; }
    public record Comment(@NotBlank @Size(max = 1000) String body) {}
    public record Rating(@Min(1) @Max(5) int score) {}
    public record Share(@NotBlank String channel) {}

    @PostMapping("/eventos")
    ResponseEntity<Map<String, Long>> publish(@Valid @RequestBody EventCommunity.Publication form, Principal principal) {
        Long id = community.publish(form, principal.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @GetMapping("/eventos/{id}/comunidad")
    EventCommunity.Discussion discussion(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, Principal principal) {
        return community.discussion(id, principal.getName(), page);
    }

    @PostMapping("/eventos/{id}/comentarios")
    ResponseEntity<Map<String, Long>> comment(@PathVariable Long id, @Valid @RequestBody Comment form, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", community.comment(id, principal.getName(), form.body())));
    }

    @DeleteMapping("/eventos/{id}/comentarios/{commentId}")
    ResponseEntity<Void> deleteComment(@PathVariable Long id, @PathVariable Long commentId, Principal principal) {
        community.deleteComment(id, commentId, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/eventos/{id}/valoracion")
    ResponseEntity<Void> rate(@PathVariable Long id, @Valid @RequestBody Rating form, Principal principal) {
        community.rate(id, principal.getName(), form.score());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/eventos/{id}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    ResponseEntity<Map<String, Long>> upload(@PathVariable Long id, @RequestParam String caption,
                                           @RequestParam MultipartFile file, Principal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(Map.of("id", community.upload(id, principal.getName(), caption, file)));
    }

    @GetMapping("/eventos/{id}/media/{mediaId}")
    ResponseEntity<ByteArrayResource> content(@PathVariable Long id, @PathVariable Long mediaId) {
        return mediaResponse(community.content(id, mediaId));
    }

    @DeleteMapping("/eventos/{id}/media/{mediaId}")
    ResponseEntity<Void> deleteMedia(@PathVariable Long id, @PathVariable Long mediaId, Principal principal) {
        community.deleteMedia(id, mediaId, principal.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/eventos/{id}/compartir")
    Map<String, String> share(@PathVariable Long id, @Valid @RequestBody Share form, Principal principal) {
        return Map.of("url", community.share(id, principal.getName(), form.channel()));
    }

    @GetMapping("/comunidad")
    java.util.List<EventCommunity.SharedEvent> feed(@RequestParam(defaultValue = "0") int page) {
        return community.feed(page);
    }

    static ResponseEntity<ByteArrayResource> mediaResponse(EventCommunity.MediaContent content) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .header("X-Content-Type-Options", "nosniff")
            .contentType(MediaType.parseMediaType(content.contentType()))
            .contentLength(content.bytes().length).body(new ByteArrayResource(content.bytes()));
    }
}

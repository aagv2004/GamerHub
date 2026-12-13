package cl.duoc.gamerhub.service;

import cl.duoc.gamerhub.model.*;
import cl.duoc.gamerhub.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class EventCommunity {
    private final EventRepository events;
    private final AccountRepository accounts;
    private final EventMediaRepository media;
    private final EventCommentRepository comments;
    private final EventRatingRepository ratings;
    private final EventShareRepository shares;
    private final EntityManager entityManager;
    private final String publicBaseUrl;

    public EventCommunity(EventRepository events, AccountRepository accounts, EventMediaRepository media,
                          EventCommentRepository comments, EventRatingRepository ratings,
                          EventShareRepository shares, EntityManager entityManager,
                          @Value("${app.public-base-url:http://localhost:8080}") String publicBaseUrl) {
        this.events = events;
        this.accounts = accounts;
        this.media = media;
        this.comments = comments;
        this.ratings = ratings;
        this.shares = shares;
        this.entityManager = entityManager;
        URI base = URI.create(publicBaseUrl);
        if (!Set.of("http", "https").contains(base.getScheme()) || base.getHost() == null
                || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null
                || !(base.getPath().isEmpty() || base.getPath().equals("/"))) {
            throw new IllegalArgumentException("PUBLIC_BASE_URL debe contener solo el origen HTTP o HTTPS del sitio.");
        }
        this.publicBaseUrl = base.getPath().equals("/")
            ? publicBaseUrl.substring(0, publicBaseUrl.length() - 1) : publicBaseUrl;
    }

    public record Publication(@NotBlank(message = "El nombre es obligatorio.") @Size(max = 100, message = "El nombre admite hasta 100 caracteres.") String title,
                              @NotBlank(message = "La categoría es obligatoria.") @Pattern(regexp = "Esports|Indie|Retro", message = "La categoría debe ser Esports, Indie o Retro.") String category,
                              @NotBlank(message = "La ciudad es obligatoria.") @Size(max = 100, message = "La ciudad admite hasta 100 caracteres.") String location,
                              @NotBlank(message = "La dirección es obligatoria.") @Size(max = 200, message = "La dirección admite hasta 200 caracteres.") String address,
                              @NotNull(message = "La fecha es obligatoria.") @FutureOrPresent(message = "La fecha debe ser desde hoy.") LocalDate date,
                              @NotNull(message = "La hora es obligatoria.") LocalTime time,
                              @NotBlank(message = "La descripción es obligatoria.") @Size(max = 2000, message = "La descripción admite hasta 2000 caracteres.") String description,
                              @NotBlank(message = "El organizador es obligatorio.") @Size(max = 100, message = "El organizador admite hasta 100 caracteres.") String organizer,
                              @Size(max = 255, message = "Los servicios admiten hasta 255 caracteres.") String services,
                              @Size(max = 255, message = "Los expositores admiten hasta 255 caracteres.") String exhibitors) {}
    public record CommentView(Long id, String author, String avatar, String body,
                              LocalDateTime createdAt, boolean own) {}
    public record MediaView(Long id, String caption, String contentType) {
        public boolean isVideo() { return contentType.equals("video/mp4"); }
    }
    public record Discussion(boolean owner, String publisher, List<MediaView> media,
                             List<CommentView> comments, long commentCount, int page, boolean hasNext,
                             double average, long ratingCount, int ownRating, String eventUrl) {}
    public record SharedEvent(Long id, Long eventId, String title, String category, String location,
                              String description, String author, LocalDateTime createdAt) {}
    public static final class MediaContent {
        private final byte[] bytes;
        private final String contentType;
        public MediaContent(byte[] bytes, String contentType) {
            this.bytes = bytes.clone();
            this.contentType = contentType;
        }
        public byte[] bytes() { return bytes.clone(); }
        public String contentType() { return contentType; }
    }

    @Transactional
    public Long publish(Publication form, String email) {
        Event event = new Event(form.title().strip(), form.category(), form.location().strip(),
            form.address().strip(), form.date(), form.time().toString(), form.description().strip(),
            form.organizer().strip(), text(form.services()), text(form.exhibitors()), false);
        event.setOwner(account(email));
        return events.save(event).getId();
    }

    public Discussion discussion(Long id, String email, int page) {
        Event event = event(id);
        Account viewer = account(email);
        if (page < 0 || page > 10000) throw badRequest("Página inválida.");
        long count = comments.countByEventIdAndApprovedTrue(id);
        var entries = comments.findByEventIdAndApprovedTrueOrderByCreatedAtDescIdDesc(id, PageRequest.of(page, 20)).stream()
            .map(c -> new CommentView(c.getId(), c.getAuthor().getNickname(), c.getAuthor().getAvatar(),
                c.getBody(), c.getCreatedAt(), c.getAuthor().getId().equals(viewer.getId())))
            .toList();
        return new Discussion(isOwner(event, viewer), event.getOwner() == null ? "GamerHub" : event.getOwner().getNickname(),
            media.summaries(id).stream().map(m -> new MediaView(m.getId(), m.getCaption(), m.getContentType())).toList(),
            entries, count, page, (page + 1L) * 20 < count,
            Math.round(ratings.average(id) * 10.0) / 10.0, ratings.countByEventId(id),
            ratings.findByEventIdAndAuthorId(id, viewer.getId()).map(EventRating::getScore).orElse(0),
            publicBaseUrl + "/eventos/" + id);
    }

    @Transactional
    public Long comment(Long id, String email, String body) {
        String value = text(body);
        if (value.isBlank() || value.length() > 1000) throw badRequest("El comentario debe tener entre 1 y 1000 caracteres.");
        return comments.save(new EventComment(event(id), account(email), value)).getId();
    }

    @Transactional
    public void deleteComment(Long eventId, Long commentId, String email) {
        EventComment comment = comments.findForUpdate(commentId).orElseThrow(EventCommunity::notFound);
        if (!comment.getEvent().getId().equals(eventId)) throw notFound();
        if (!comment.getAuthor().getId().equals(account(email).getId())) throw forbidden();
        comments.delete(comment);
    }

    @Transactional
    public void rate(Long id, String email, int score) {
        if (score < 1 || score > 5) throw badRequest("La valoración debe estar entre 1 y 5.");
        Event event = lockedEvent(id);
        Account author = account(email);
        var rating = ratings.findByEventIdAndAuthorId(id, author.getId())
            .orElseGet(() -> new EventRating(event, author, score));
        rating.setScore(score);
        ratings.save(rating);
    }

    @Transactional
    public Long upload(Long id, String email, String caption, MultipartFile file) {
        Event event = lockedEvent(id);
        requireOwner(event, account(email));
        String label = text(caption);
        if (label.isBlank() || label.length() > 100) throw badRequest("Describe el archivo con entre 1 y 100 caracteres.");
        if (file == null || file.isEmpty() || file.getSize() > 6 * 1024 * 1024) {
            throw badRequest("El archivo debe pesar entre 1 byte y 6 MB.");
        }
        if (media.countByEventId(id) >= 8) throw badRequest("El evento ya tiene el máximo de 8 archivos.");
        try {
            byte[] bytes = file.getBytes();
            String type;
            String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
            if (original.endsWith(".mp4") && "video/mp4".equals(file.getContentType())) {
                if (!validMp4(bytes)) throw badRequest("El video no tiene una cabecera MP4 válida.");
                type = "video/mp4";
            } else {
                if (bytes.length > 2 * 1024 * 1024) throw badRequest("Las fotos no deben superar 2 MB.");
                try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                    var readers = ImageIO.getImageReaders(input);
                    if (!readers.hasNext()) throw badRequest("Solo se aceptan fotos JPEG/PNG y videos MP4.");
                    var reader = readers.next();
                    try {
                        reader.setInput(input);
                        String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                        if (!Set.of("jpeg", "png").contains(format)
                                || !original.matches(".*\\.(jpg|jpeg|png)$")
                                || !Set.of("image/jpeg", "image/png").contains(String.valueOf(file.getContentType()))
                                || (long) reader.getWidth(0) * reader.getHeight(0) > 16_000_000L) {
                            throw badRequest("La foto debe ser JPEG o PNG y no superar 16 megapíxeles.");
                        }
                        var image = reader.read(0);
                        var output = new ByteArrayOutputStream();
                        ImageIO.write(image, format, output);
                        bytes = output.toByteArray();
                        if (bytes.length > 6 * 1024 * 1024) throw badRequest("La foto procesada supera el tamaño permitido.");
                        type = format.equals("png") ? "image/png" : "image/jpeg";
                    } finally {
                        reader.dispose();
                    }
                }
            }
            return media.save(new EventMedia(event, label, type, bytes)).getId();
        } catch (IOException exception) {
            throw badRequest("No se pudo leer el archivo. Comprueba su formato.");
        }
    }

    public MediaContent content(Long eventId, Long mediaId) {
        var item = media.findById(mediaId).orElseThrow(EventCommunity::notFound);
        if (!item.getEvent().getId().equals(eventId)) throw notFound();
        return new MediaContent(item.getContent(), item.getContentType());
    }

    @Transactional
    public void deleteMedia(Long eventId, Long mediaId, String email) {
        Event event = lockedEvent(eventId);
        requireOwner(event, account(email));
        var item = media.findById(mediaId).orElseThrow(EventCommunity::notFound);
        if (!item.getEvent().getId().equals(eventId)) throw notFound();
        media.delete(item);
    }

    @Transactional
    public String share(Long id, String email, String channel) {
        String selected = text(channel);
        if (!Set.of("sitio", "whatsapp", "facebook", "x").contains(selected)) throw badRequest("Canal no válido.");
        Event event = lockedEvent(id);
        Account author = account(email);
        requireOwner(event, author);
        if (!shares.existsByEventIdAndAuthorIdAndChannel(id, author.getId(), selected)) {
            shares.save(new EventShare(event, author, selected));
        }
        String url = publicBaseUrl + "/eventos/" + id;
        return switch (selected) {
            case "whatsapp" -> "https://wa.me/?text=" + encode(event.getTitle() + " " + url);
            case "facebook" -> "https://www.facebook.com/sharer/sharer.php?u=" + encode(url);
            case "x" -> "https://twitter.com/intent/tweet?text=" + encode(event.getTitle()) + "&url=" + encode(url);
            default -> "/comunidad";
        };
    }

    public List<SharedEvent> feed(int page) {
        if (page < 0 || page > 10000) throw badRequest("Página inválida.");
        return shares.findByChannelOrderByCreatedAtDescIdDesc("sitio", PageRequest.of(page, 20)).stream()
            .map(s -> new SharedEvent(s.getId(), s.getEvent().getId(), s.getEvent().getTitle(),
                s.getEvent().getCategory(), s.getEvent().getLocation(), s.getEvent().getDescription(),
                s.getAuthor().getNickname(), s.getCreatedAt())).toList();
    }

    private Event event(Long id) { return events.findById(id).orElseThrow(EventCommunity::notFound); }
    private Event lockedEvent(Long id) {
        Event event = entityManager.find(Event.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (event == null) throw notFound();
        return event;
    }
    private Account account(String email) {
        return accounts.findByEmail(email).orElseThrow(EventCommunity::forbidden);
    }
    private boolean isOwner(Event event, Account author) {
        return event.getOwner() != null && event.getOwner().getId().equals(author.getId());
    }
    private void requireOwner(Event event, Account author) { if (!isOwner(event, author)) throw forbidden(); }
    private static String text(String value) { return value == null ? "" : value.strip(); }
    private static String encode(String value) { return URLEncoder.encode(value, StandardCharsets.UTF_8); }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
    private static ResponseStatusException notFound() { return new ResponseStatusException(HttpStatus.NOT_FOUND); }
    private static ResponseStatusException forbidden() { return new ResponseStatusException(HttpStatus.FORBIDDEN); }

    private boolean validMp4(byte[] bytes) {
        if (bytes.length < 24 || !new String(bytes, 4, 4, StandardCharsets.US_ASCII).equals("ftyp")) return false;
        long boxSize = Integer.toUnsignedLong(java.nio.ByteBuffer.wrap(bytes, 0, 4).getInt());
        if (boxSize < 20 || boxSize > bytes.length || boxSize > 1024) return false;
        Set<String> brands = Set.of("isom", "iso2", "mp41", "mp42", "avc1", "M4V ", "iso5", "iso6");
        for (int offset = 8; offset + 4 <= boxSize; offset += 4) {
            if (offset != 12 && brands.contains(new String(bytes, offset, 4, StandardCharsets.US_ASCII))) return true;
        }
        return false;
    }
}

package cl.duoc.gamerhub.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_shares", uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "author_id", "channel"}))
public class EventShare {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account author;
    @Column(nullable = false, length = 20)
    private String channel;
    @Column(nullable = false)
    private LocalDateTime createdAt;

    protected EventShare() {}
    public EventShare(Event event, Account author, String channel) {
        this.event = event;
        this.author = author;
        this.channel = channel;
        this.createdAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public Account getAuthor() { return author; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}

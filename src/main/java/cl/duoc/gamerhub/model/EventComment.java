package cl.duoc.gamerhub.model;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_comments")
public class EventComment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account author;
    @Column(nullable = false, length = 1000)
    private String body;
    @Column(nullable = false)
    private LocalDateTime createdAt;
    @Column(nullable = false)
    @ColumnDefault("true")
    private boolean approved;

    protected EventComment() {}
    public EventComment(Event event, Account author, String body) {
        this.event = event;
        this.author = author;
        this.body = body;
        this.createdAt = LocalDateTime.now();
    }
    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public Account getAuthor() { return author; }
    public String getBody() { return body; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public boolean isApproved() { return approved; }
    public void approve() { approved = true; }
}

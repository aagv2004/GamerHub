package cl.duoc.gamerhub.model;

import jakarta.persistence.*;

@Entity
@Table(name = "event_ratings", uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "author_id"}))
public class EventRating {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Account author;
    @Column(nullable = false)
    private int score;

    protected EventRating() {}
    public EventRating(Event event, Account author, int score) {
        this.event = event;
        this.author = author;
        this.score = score;
    }
    public int getScore() { return score; }
    public void setScore(int score) { this.score = score; }
}

package cl.duoc.gamerhub.model;

import jakarta.persistence.*;

@Entity
@Table(name = "event_media")
public class EventMedia {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Event event;
    @Column(nullable = false, length = 100)
    private String caption;
    @Column(nullable = false, length = 30)
    private String contentType;
    @Lob @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] content;

    protected EventMedia() {}
    public EventMedia(Event event, String caption, String contentType, byte[] content) {
        this.event = event;
        this.caption = caption;
        this.contentType = contentType;
        this.content = content;
    }
    public Long getId() { return id; }
    public Event getEvent() { return event; }
    public String getCaption() { return caption; }
    public String getContentType() { return contentType; }
    public byte[] getContent() { return content; }
}

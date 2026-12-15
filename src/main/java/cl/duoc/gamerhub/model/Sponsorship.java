package cl.duoc.gamerhub.model;

import jakarta.persistence.*;

@Entity
@Table(name = "sponsorships")
public class Sponsorship {
    public enum Placement { HOME, CATALOG, EVENT }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id")
    private Event event;
    @Column(nullable = false, length = 80)
    private String brand;
    @Column(nullable = false, length = 240)
    private String message;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Placement placement;

    protected Sponsorship() {}

    public Sponsorship(Account account) {
        this.account = account;
    }

    public void update(String brand, String message, Placement placement, Event event) {
        this.brand = brand.strip();
        this.message = message.strip();
        this.placement = placement;
        this.event = event;
    }

    public Long getId() { return id; }
    public String getBrand() { return brand; }
    public String getMessage() { return message; }
    public Placement getPlacement() { return placement; }
    public Event getEvent() { return event; }
}

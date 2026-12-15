package cl.duoc.gamerhub.model;
import jakarta.persistence.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.DynamicUpdate;
@Entity
@DynamicUpdate
@Table(name="accounts")
public class Account {
    public static final String PRIMARY_ADMIN_EMAIL = "admin@gamerhub.test";
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true) private String email;
    @Column(nullable=false) private String password;
    private String name;
    private String nickname;
    private String games="";
    private String avatar="🎮";
    private boolean notifications;
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean administrator;
    @Column(nullable = false)
    @ColumnDefault("true")
    private boolean enabled = true;
    @Column(nullable = false)
    @ColumnDefault("false")
    private boolean company;
    protected Account() {}
    public Account(String name,String email,String password) { this.name=name; this.nickname=name; this.email=email; this.password=password; }
    public Long getId(){return id;}
    public String getEmail(){return email;}
    public String getPassword(){return password;}
    public void updatePassword(String password){this.password=password;}
    public String getName(){return name;}
    public String getNickname(){return nickname;}
    public String getGames(){return games;}
    public String getAvatar(){return avatar;}
    public boolean isNotifications(){return notifications;}
    public boolean isAdministrator() { return administrator; }
    public boolean isEnabled() { return enabled; }
    public boolean isCompany() { return company; }
    public void registerAsCompany() { company = true; }
    public void updateAccess(boolean administrator, boolean enabled) {
        this.administrator = administrator;
        this.enabled = enabled;
    }
    public void updateProfile(String nickname,String games,String avatar,boolean notifications){this.nickname=nickname;this.games=games;this.avatar=avatar;this.notifications=notifications;}
}

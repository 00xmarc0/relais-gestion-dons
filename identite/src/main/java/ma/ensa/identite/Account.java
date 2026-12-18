package ma.ensa.identite;

import jakarta.persistence.*;
@Entity
class Account {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
    @Column(nullable=false, unique=true) String email;
    String nom;
    String secret;
    String role;
    String sessionHash;
    java.time.Instant expiration;
}

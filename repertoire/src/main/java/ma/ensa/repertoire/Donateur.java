package ma.ensa.repertoire;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.math.BigDecimal;

@Entity
public class Donateur {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    public boolean archive;
    @Column(nullable=false) public String nom;
    @Column(nullable=false) public String email;
}

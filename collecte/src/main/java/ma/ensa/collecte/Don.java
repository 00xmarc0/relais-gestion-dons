package ma.ensa.collecte;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.math.BigDecimal;

@Entity
public class Don {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false) public Long donateurId;
    @Column(nullable=false) public Long campagneId;
    @Column(nullable=false,precision=14,scale=2) public BigDecimal montant;
    @Column(nullable=false) public LocalDate dateDon;
}

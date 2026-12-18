package ma.ensa.repertoire;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.math.BigDecimal;

@Entity
public class Campagne {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    public boolean archive;
    @Column(nullable=false) public String nom;
    @Column(nullable=false) public Long associationId;
    @Column(nullable=false,precision=14,scale=2) public BigDecimal objectif;
    @Column(nullable=false) public LocalDate debut;
    @Column(nullable=false) public LocalDate fin;
}

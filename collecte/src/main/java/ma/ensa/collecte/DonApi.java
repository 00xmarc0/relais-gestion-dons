package ma.ensa.collecte;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class DonApi {
    record Input(@NotNull @Positive Long donateurId,@NotNull @Positive Long campagneId,
                 @NotNull @DecimalMin("0.01") @Digits(integer=12,fraction=2) BigDecimal montant,
                 @NotNull @PastOrPresent LocalDate dateDon) {}
    record Report(BigDecimal total,long nombre,Map<Long,BigDecimal> parCampagne,Map<Long,BigDecimal> parDonateur) {}
    private final DonRepository repo;
    private final DirectoryClient directory;
    DonApi(DonRepository repo,DirectoryClient directory) {this.repo=repo; this.directory=directory;}

    @GetMapping("/dons") List<Don> list() {return repo.findAll(org.springframework.data.domain.Sort.by("id").descending());}
    @GetMapping("/dons/{id}") Don one(@PathVariable long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Don introuvable"));
    }
    @PostMapping("/dons") @ResponseStatus(HttpStatus.CREATED)
    Don create(@Valid @RequestBody Input input) {return write(new Don(),input);}
    @PutMapping("/dons/{id}") Don update(@PathVariable long id,@Valid @RequestBody Input input) {return write(one(id),input);}
    private Don write(Don d,Input u) {
        directory.check(u.donateurId(),u.campagneId(),u.dateDon());
        d.donateurId=u.donateurId(); d.campagneId=u.campagneId(); d.dateDon=u.dateDon(); d.montant=u.montant();
        return repo.save(d);
    }
    @DeleteMapping("/dons/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable long id) {repo.delete(one(id));}
    @GetMapping("/rapports") Report report(@RequestParam(required=false) LocalDate debut,@RequestParam(required=false) LocalDate fin) {
        if(debut!=null && fin!=null && debut.isAfter(fin)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Période inversée");
        BigDecimal total=BigDecimal.ZERO; long count=0;
        Map<Long,BigDecimal> campaigns=new TreeMap<>(),donors=new TreeMap<>();
        for(var d:list()) {
            if((debut!=null && d.dateDon.isBefore(debut)) || (fin!=null && d.dateDon.isAfter(fin))) continue;
            campaigns.merge(d.campagneId,d.montant,BigDecimal::add); donors.merge(d.donateurId,d.montant,BigDecimal::add);
            total=total.add(d.montant); count++;
        }
        return new Report(total,count,campaigns,donors);
    }
}

package ma.ensa.repertoire;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Transactional
@RequestMapping("/api/associations")
class AssociationApi {
    record Input(@NotBlank @Size(max=100) String nom, @NotBlank @Size(max=80) String ville, @NotBlank @Size(max=250) String objet) {}
    private final AssociationRepository repo;
    private final CampagneRepository campagnes;
    AssociationApi(AssociationRepository repo, CampagneRepository campagnes) { this.repo=repo; this.campagnes=campagnes; }

    @GetMapping List<Association> list() {return repo.findAll(org.springframework.data.domain.Sort.by("id"));}
    @GetMapping("/{id}") Association one(@PathVariable long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Fiche introuvable"));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    Association create(@Valid @RequestBody Input input) {return write(new Association(),input);}
    @PutMapping("/{id}") Association update(@PathVariable long id,@Valid @RequestBody Input input) {return write(one(id),input);}
    private Association write(Association row, Input input) {
        if(row.archive) throw new ResponseStatusException(HttpStatus.CONFLICT,"Fiche archivée");
        row.nom=input.nom().strip();
        row.ville=input.ville().strip();
        row.objet=input.objet().strip();
        return repo.save(row);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable long id) {
        var row=one(id);
        if(campagnes.existsByAssociationIdAndArchiveFalse(id)) throw new ResponseStatusException(HttpStatus.CONFLICT,"Archivez d’abord les campagnes associées");
        row.archive=true;
    }
}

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
@RequestMapping("/api/campagnes")
class CampagneApi {
    record Input(@NotBlank @Size(max=120) String nom, @Positive @NotNull Long associationId, @DecimalMin("0.01") @Digits(integer=12,fraction=2) @NotNull BigDecimal objectif, @NotNull LocalDate debut, @NotNull LocalDate fin) {}
    private final CampagneRepository repo;
    private final AssociationRepository associations;
    CampagneApi(CampagneRepository repo, AssociationRepository associations) { this.repo=repo; this.associations=associations; }

    @GetMapping List<Campagne> list() {return repo.findAll(org.springframework.data.domain.Sort.by("id"));}
    @GetMapping("/{id}") Campagne one(@PathVariable long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Fiche introuvable"));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    Campagne create(@Valid @RequestBody Input input) {return write(new Campagne(),input);}
    @PutMapping("/{id}") Campagne update(@PathVariable long id,@Valid @RequestBody Input input) {return write(one(id),input);}
    private Campagne write(Campagne row, Input input) {
        if(row.archive) throw new ResponseStatusException(HttpStatus.CONFLICT,"Fiche archivée");
        if(input.fin().isBefore(input.debut())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Vérifiez les dates");
        if(row.id!=null && (!row.associationId.equals(input.associationId()) || !row.debut.equals(input.debut()) || !row.fin.equals(input.fin())))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"L’association et les dates sont fixées à la création");
        if(associations.findById(input.associationId()).filter(a -> !a.archive).isEmpty())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Association indisponible");
        row.nom=input.nom().strip();
        row.associationId=input.associationId();
        row.objectif=input.objectif();
        row.debut=input.debut();
        row.fin=input.fin();
        return repo.save(row);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable long id) {
        var row=one(id);
        row.archive=true;
    }
}

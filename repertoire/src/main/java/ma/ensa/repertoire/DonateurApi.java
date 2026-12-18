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
@RequestMapping("/api/donateurs")
class DonateurApi {
    record Input(@NotBlank @Size(max=100) String nom, @Email @NotBlank @Size(max=200) String email) {}
    private final DonateurRepository repo;
    DonateurApi(DonateurRepository repo) { this.repo=repo;  }

    @GetMapping List<Donateur> list() {return repo.findAll(org.springframework.data.domain.Sort.by("id"));}
    @GetMapping("/{id}") Donateur one(@PathVariable long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Fiche introuvable"));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    Donateur create(@Valid @RequestBody Input input) {return write(new Donateur(),input);}
    @PutMapping("/{id}") Donateur update(@PathVariable long id,@Valid @RequestBody Input input) {return write(one(id),input);}
    private Donateur write(Donateur row, Input input) {
        if(row.archive) throw new ResponseStatusException(HttpStatus.CONFLICT,"Fiche archivée");
        row.nom=input.nom().strip();
        row.email=input.email().strip();
        return repo.save(row);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void archive(@PathVariable long id) {
        var row=one(id);
        row.archive=true;
    }
}

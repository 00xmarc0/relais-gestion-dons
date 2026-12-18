package ma.ensa.identite;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Transactional
class IdentityApi {
    record Login(@NotBlank @Email String email, @NotBlank String password) {}
    record UserInput(@NotBlank @Size(max=100) String nom, @Email @NotBlank String email,
                     @Pattern(regexp="ADMIN|GESTIONNAIRE") @NotNull String role,
                     @Size(max=72) String password) {}
    record User(Long id, String nom, String email, String role) {
        static User of(Account a) { return new User(a.id,a.nom,a.email,a.role); }
    }
    private final Accounts accounts;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    IdentityApi(Accounts accounts) { this.accounts = accounts; }

    @Bean ApplicationRunner initialize(@Value("${ADMIN_EMAIL:admin@association.test}") String email,
                                      @Value("${ADMIN_PASSWORD}") String password) {
        return args -> {
            if (accounts.count()==0) save(new Account(), new UserInput("Administrateur",email,"ADMIN",password));
        };
    }
    private String key(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    private Account current(String header) {
        if (header==null || !header.startsWith("Bearer ")) throw denied();
        return accounts.findBySessionHash(key(header.substring(7)))
            .filter(a -> a.expiration!=null && a.expiration.isAfter(Instant.now())).orElseThrow(this::denied);
    }
    private ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Connexion requise ou identifiants incorrects");
    }
    private Account admin(String h) {
        var a=current(h);
        if (!"ADMIN".equals(a.role)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrateur requis");
        return a;
    }
    private Account get(long id) {return accounts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Compte introuvable"));}
    private User save(Account a,UserInput u) {
        String email=u.email().strip().toLowerCase(Locale.ROOT);
        if (accounts.findByEmail(email).filter(other -> !Objects.equals(other.id,a.id)).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Adresse déjà utilisée");
        if (a.id==null || (u.password()!=null && !u.password().isBlank())) {
            if (u.password()==null || u.password().length()<10 || u.password().getBytes(StandardCharsets.UTF_8).length>72)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Mot de passe de 10 caractères minimum et 72 octets maximum");
            a.secret=encoder.encode(u.password());
        }
        a.nom=u.nom().strip(); a.email=email; a.role=u.role(); a.sessionHash=null; a.expiration=null;
        return User.of(accounts.save(a));
    }
    @PostMapping("/api/auth/login") Map<String,Object> login(@Valid @RequestBody Login u) {
        var a=accounts.findByEmail(u.email().strip().toLowerCase(Locale.ROOT)).orElseThrow(this::denied);
        if (!encoder.matches(u.password(),a.secret)) throw denied();
        String token=UUID.randomUUID().toString()+UUID.randomUUID();
        a.sessionHash=key(token); a.expiration=Instant.now().plusSeconds(8*3600);
        return Map.of("token",token,"user",User.of(a));
    }
    @GetMapping("/api/auth/me") User me(@RequestHeader(value="Authorization",required=false) String h) {return User.of(current(h));}
    @PostMapping("/api/auth/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@RequestHeader("Authorization") String h) {current(h).sessionHash=null;}
    @GetMapping("/api/utilisateurs") List<User> users(@RequestHeader("Authorization") String h) {
        admin(h); return accounts.findAll().stream().map(User::of).toList();
    }
    @GetMapping("/api/utilisateurs/{id}") User user(@PathVariable long id,@RequestHeader("Authorization") String h) {admin(h);return User.of(get(id));}
    @PostMapping("/api/utilisateurs") @ResponseStatus(HttpStatus.CREATED)
    User create(@RequestHeader("Authorization") String h,@Valid @RequestBody UserInput u) {admin(h);return save(new Account(),u);}
    @PutMapping("/api/utilisateurs/{id}") User update(@PathVariable long id,@RequestHeader("Authorization") String h,@Valid @RequestBody UserInput u) {
        var me=admin(h); if(me.id==id && !u.role().equals("ADMIN")) throw new ResponseStatusException(HttpStatus.CONFLICT,"Conservez votre rôle administrateur");
        return save(get(id),u);
    }
    @DeleteMapping("/api/utilisateurs/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    void remove(@PathVariable long id,@RequestHeader("Authorization") String h) {
        if(admin(h).id==id) throw new ResponseStatusException(HttpStatus.CONFLICT,"Votre compte est en cours d’utilisation");
        accounts.delete(get(id));
    }
}

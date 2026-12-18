package ma.ensa.collecte;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDate;

@Configuration
class RestConfig {
    @Bean @LoadBalanced RestTemplate rest() {
        var factory=new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000); factory.setReadTimeout(5000);
        return new RestTemplate(factory);
    }
}
@Component
class DirectoryClient {
    record Contact(boolean archive) {}
    record Campaign(boolean archive, LocalDate debut, LocalDate fin) {}
    private final RestTemplate client;
    DirectoryClient(RestTemplate client) {this.client=client;}
    private <T> T get(String path,Class<T> type) {
        try {return client.getForObject("http://repertoire/api/"+path,type);}
        catch(HttpClientErrorException.NotFound e) {throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,"Référence inconnue");}
        catch(RestClientException | IllegalStateException e) {throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Répertoire indisponible");}
    }
    void check(long donor,long campaign,LocalDate date) {
        if(get("donateurs/"+donor,Contact.class).archive()) throw new ResponseStatusException(HttpStatus.CONFLICT,"Donateur archivé");
        var c=get("campagnes/"+campaign,Campaign.class);
        if(c.archive() || date.isBefore(c.debut()) || date.isAfter(c.fin())) throw new ResponseStatusException(HttpStatus.CONFLICT,"Campagne archivée ou date hors campagne");
    }
}

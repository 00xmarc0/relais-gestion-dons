package ma.ensa.passerelle;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.*;
import org.springframework.web.server.*;
import reactor.core.publisher.Mono;

@Configuration
class GatewayConfig {
    @Bean @LoadBalanced WebClient.Builder clients() { return WebClient.builder(); }
    @Bean RouteLocator routes(RouteLocatorBuilder r) {
        return r.routes()
          .route("comptes", p -> p.path("/api/auth/**","/api/utilisateurs","/api/utilisateurs/**").uri("lb://identite"))
          .route("repertoire", p -> p.path("/api/associations/**","/api/donateurs/**","/api/campagnes/**").uri("lb://repertoire"))
          .route("collecte", p -> p.path("/api/dons/**","/api/rapports/**").uri("lb://collecte")).build();
    }
    @Bean WebFilter sessions(@LoadBalanced WebClient.Builder clients) {
        var identity=clients.build();
        return (exchange, chain) -> {
            String path=exchange.getRequest().getPath().value();
            if (!path.startsWith("/api/") || path.startsWith("/api/auth/")) return chain.filter(exchange);
            String h=exchange.getRequest().getHeaders().getFirst("Authorization");
            if (h==null) {exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);return exchange.getResponse().setComplete();}
            return identity.get().uri("http://identite/api/auth/me").header("Authorization",h).exchangeToMono(
                res -> Mono.just(res.statusCode())).timeout(java.time.Duration.ofSeconds(5))
                .onErrorReturn(HttpStatus.SERVICE_UNAVAILABLE).flatMap(status -> {
                    if(status.is2xxSuccessful()) return chain.filter(exchange);
                    exchange.getResponse().setStatusCode(status.value()==401 ? HttpStatus.UNAUTHORIZED : HttpStatus.SERVICE_UNAVAILABLE);
                    return exchange.getResponse().setComplete();
                });
        };
    }
}

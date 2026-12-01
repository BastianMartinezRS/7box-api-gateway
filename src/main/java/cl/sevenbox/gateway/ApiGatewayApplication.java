package cl.sevenbox.gateway;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayApplication.class, args);
    }

    @Bean
    public RouteLocator sevenboxRoutes(
            RouteLocatorBuilder builder,
            @Value("${app.services.usuarios-url:http://localhost:8081}") String usuariosUrl,
            @Value("${app.services.peliculas-url:http://localhost:8082}") String peliculasUrl,
            @Value("${app.services.resenas-url:http://localhost:8083}") String resenasUrl) {
        return builder.routes()
                .route("usuarios-service", r -> r
                        .path("/api/auth/**", "/api/admin/usuarios/**")
                        .filters(f -> f.dedupeResponseHeader(
                                "Access-Control-Allow-Origin Access-Control-Allow-Credentials",
                                "RETAIN_UNIQUE"))
                        .uri(usuariosUrl))
                // Rutas de reseñas bajo /api/peliculas/{id}/resenas deben evaluarse antes que /api/peliculas/**
                .route("resenas-por-pelicula", r -> r
                        .order(-1)
                        .path("/api/peliculas/*/resenas", "/api/peliculas/*/resenas/**")
                        .filters(f -> f.dedupeResponseHeader(
                                "Access-Control-Allow-Origin Access-Control-Allow-Credentials",
                                "RETAIN_UNIQUE"))
                        .uri(resenasUrl))
                .route("resenas-service", r -> r
                        .path("/api/resenas/**")
                        .filters(f -> f.dedupeResponseHeader(
                                "Access-Control-Allow-Origin Access-Control-Allow-Credentials",
                                "RETAIN_UNIQUE"))
                        .uri(resenasUrl))
                .route("peliculas-service", r -> r
                        .order(1)
                        .path("/api/peliculas/**")
                        .filters(f -> f.dedupeResponseHeader(
                                "Access-Control-Allow-Origin Access-Control-Allow-Credentials",
                                "RETAIN_UNIQUE"))
                        .uri(peliculasUrl))
                .build();
    }

    @Bean
    public CorsWebFilter corsWebFilter(
            @Value("${app.cors.allowed-origins:*}") String allowedOriginsRaw) {
        List<String> allowedOrigins = Arrays.stream(allowedOriginsRaw.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(allowedOrigins.isEmpty() ? List.of("*") : allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsWebFilter(source);
    }
}

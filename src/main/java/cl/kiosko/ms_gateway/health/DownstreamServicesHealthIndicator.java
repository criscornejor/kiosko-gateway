package cl.kiosko.ms_gateway.health;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.ReactiveHealthIndicator;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component("downstreamServices")
public class DownstreamServicesHealthIndicator implements ReactiveHealthIndicator {

    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(2);

    private final WebClient webClient;
    private final Map<String, String> services;

    public DownstreamServicesHealthIndicator(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
        this.services = Map.ofEntries(
                Map.entry("ms_auth", "http://localhost:8091/actuator/health"),
                Map.entry("ms_inventario", "http://localhost:8081/actuator/health"),
                Map.entry("ms_notificaciones", "http://localhost:8089/actuator/health"),
                Map.entry("ms_reportes", "http://localhost:8088/actuator/health"),
                Map.entry("ms_auditoria", "http://localhost:8090/actuator/health"),
                Map.entry("ms_clientes", "http://localhost:8084/actuator/health"),
                Map.entry("ms_pagos", "http://localhost:8086/actuator/health"),
                Map.entry("ms_promociones", "http://localhost:8087/actuator/health"),
                Map.entry("ms_proveedores", "http://localhost:8085/actuator/health"),
                Map.entry("ms_usuarios", "http://localhost:8083/actuator/health"),
                Map.entry("ms_ventas", "http://localhost:8082/actuator/health"));
    }

    @Override
    public Mono<Health> health() {
        return Flux.fromIterable(services.entrySet())
                .flatMap(this::checkService)
                .collectList()
                .map(results -> {
                    Map<String, Object> details = new LinkedHashMap<>();
                    boolean allUp = true;

                    for (ServiceHealthResult result : results) {
                        Map<String, Object> serviceDetail = new LinkedHashMap<>();
                        serviceDetail.put("url", result.url());
                        serviceDetail.put("status", result.up() ? "UP" : "DOWN");
                        if (!result.message().isBlank()) {
                            serviceDetail.put("message", result.message());
                        }
                        details.put(result.serviceName(), serviceDetail);

                        if (!result.up()) {
                            allUp = false;
                        }
                    }

                    if (allUp) {
                        return Health.up().withDetails(details).build();
                    }

                    return Health.down().withDetails(details).build();
                });
    }

    private Mono<ServiceHealthResult> checkService(Map.Entry<String, String> service) {
        String serviceName = service.getKey();
        String url = service.getValue();

        return webClient.get()
                .uri(url)
                .retrieve()
                .toBodilessEntity()
                .timeout(REQUEST_TIMEOUT)
                .map(response -> {
                    boolean isUp = response.getStatusCode().is2xxSuccessful();
                    String message = "HTTP " + response.getStatusCode().value();
                    return new ServiceHealthResult(serviceName, url, isUp, message);
                })
                .onErrorResume(ex -> Mono.just(new ServiceHealthResult(serviceName, url, false, ex.getMessage())));
    }

    private record ServiceHealthResult(String serviceName, String url, boolean up, String message) {
    }
}

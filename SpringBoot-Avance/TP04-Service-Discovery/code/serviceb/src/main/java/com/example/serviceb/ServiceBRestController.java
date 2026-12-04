package com.example.serviceb;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import java.util.List;

@RestController
public class ServiceBRestController {

    private final DiscoveryClient discoveryClient;
    private final RestClient restClient;
    private final RestClient loadBalancedClient;

    public ServiceBRestController(DiscoveryClient discoveryClient,
                                  @Qualifier("restClientBuilder") RestClient.Builder restClientBuilder,
                                  @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder loadBalancedBuilder) {
        this.discoveryClient = discoveryClient;
        this.restClient = restClientBuilder.build();
        this.loadBalancedClient = loadBalancedBuilder.build();
    }

    /** Version du guide : on demande à l'annuaire les instances de "servicea" et on appelle la première. */
    @GetMapping("/helloEureka")
    public ResponseEntity<String> helloEureka() {
        List<ServiceInstance> instances = discoveryClient.getInstances("servicea");
        if (instances.isEmpty()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("Aucune instance de servicea dans l'annuaire");
        }
        ServiceInstance instance = instances.get(0);
        String reponse = restClient.get().uri(instance.getUri() + "/helloWorld").retrieve().body(String.class);
        return ResponseEntity.ok(reponse);
    }

    /** Variante : répartition de charge automatique entre les instances. */
    @GetMapping("/helloEureka/lb")
    public String helloEurekaRepartie() {
        return loadBalancedClient.get().uri("http://servicea/helloWorld").retrieve().body(String.class);
    }

    /** Ce que Service B voit dans l'annuaire. */
    @GetMapping("/annuaire")
    public List<String> annuaire() {
        return discoveryClient.getServices().stream()
                .flatMap(s -> discoveryClient.getInstances(s).stream().map(i -> s + " → " + i.getUri()))
                .toList();
    }
}

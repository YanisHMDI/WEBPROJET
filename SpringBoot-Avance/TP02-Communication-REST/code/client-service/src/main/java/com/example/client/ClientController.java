package com.example.client;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.util.Map;

@RestController
@RequestMapping("/client")
public class ClientController {

    private final RestClient produitClient;

    public ClientController(RestClient produitClient) {
        this.produitClient = produitClient;
    }

    /**
     * client-service est serveur pour l'appelant (curl) et client HTTP de produit-service :
     * GET /client/produit/1  →  GET http://localhost:8080/produits/1
     */
    @GetMapping("/produit/{id}")
    public ResponseEntity<?> produit(@PathVariable Long id) {
        try {
            Produit produit = produitClient.get().uri("/produits/{id}", id).retrieve().body(Produit.class);
            return ResponseEntity.ok(produit);
        } catch (HttpClientErrorException.NotFound e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("erreur", "Produit " + id + " inconnu"));
        } catch (ResourceAccessException e) {
            // produit-service arrêté ou injoignable : on le dit clairement au lieu d'une erreur 500
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("erreur", "produit-service indisponible"));
        }
    }
}

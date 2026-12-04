package com.example.produit;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/produits")
public class ProduitController {

    /** Produits gardés en mémoire (ConcurrentHashMap : plusieurs requêtes peuvent arriver en même temps). */
    private final Map<Long, Produit> produits = new ConcurrentHashMap<>(Map.of(
            1L, new Produit(1L, "Ordinateur", 1200),
            2L, new Produit(2L, "Clavier", 50),
            3L, new Produit(3L, "Ecran", 300)));

    @GetMapping
    public Collection<Produit> tous() {
        return produits.values();
    }

    /** Recherche par identifiant : 200 + produit, ou 404 s'il n'existe pas. */
    @GetMapping("/{id}")
    public ResponseEntity<Produit> parId(@PathVariable Long id) {
        Produit produit = produits.get(id);
        return produit == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(produit);
    }

    /** Création : le corps JSON est converti en Produit grâce à @RequestBody. */
    @PostMapping
    public ResponseEntity<Produit> creer(@RequestBody Produit produit) {
        if (produit.id() == null || produit.nom() == null || produit.nom().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        if (produits.putIfAbsent(produit.id(), produit) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build(); // id déjà utilisé
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(produit);
    }
}

package com.example.produit;

/** Un record Java est converti automatiquement en JSON : {"id":1,"nom":"Ordinateur","prix":1200} */
public record Produit(Long id, String nom, double prix) {
}

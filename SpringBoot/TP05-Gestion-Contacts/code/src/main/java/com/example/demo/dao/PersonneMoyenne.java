package com.example.demo.dao;

import com.example.demo.entities.Personne;

/** Résultat de la requête « moyenne des notes par personne ». */
public record PersonneMoyenne(Personne personne, Double moyenne) {
}

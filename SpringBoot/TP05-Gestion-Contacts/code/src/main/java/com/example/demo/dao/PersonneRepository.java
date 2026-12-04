package com.example.demo.dao;

import com.example.demo.entities.Personne;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface PersonneRepository extends JpaRepository<Personne, Integer> {

    /** Personnes ne possédant aucun contact (requête dérivée du nom). */
    List<Personne> findByContactsIsEmptyOrderByNomAsc();

    /** La personne qui possède ce contact. */
    List<Personne> findDistinctByContactsEmail(String email);

    /**
     * Moyenne des notes des contacts de chaque personne, de la plus haute à la plus basse.
     * La jointure interne écarte les personnes sans contact (pas de moyenne possible).
     */
    @Query("""
            select new com.example.demo.dao.PersonneMoyenne(p, avg(c.note))
            from Personne p join p.contacts c
            group by p
            order by avg(c.note) desc
            """)
    List<PersonneMoyenne> moyennesDesNotes();
}

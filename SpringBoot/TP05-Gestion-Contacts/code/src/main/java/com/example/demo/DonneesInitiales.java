package com.example.demo;

import com.example.demo.dao.PersonneRepository;
import com.example.demo.entities.Contact;
import com.example.demo.entities.Personne;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Remplit la base au démarrage pour avoir quelque chose à afficher. */
@Component
public class DonneesInitiales implements CommandLineRunner {

    private final PersonneRepository personnes;

    public DonneesInitiales(PersonneRepository personnes) {
        this.personnes = personnes;
    }

    @Override
    public void run(String... args) {
        if (personnes.count() > 0) {
            return;
        }
        Personne dupont = new Personne("Dupont", "Jean", "12 rue de Paris, Paris");
        dupont.ajouterContact(new Contact("Alice", "alice@mail.fr", 15));
        dupont.ajouterContact(new Contact("Bruno", "bruno@mail.fr", 8));

        Personne martin = new Personne("Martin", "Claire", "3 place Bellecour, Lyon");
        martin.ajouterContact(new Contact("Chloé", "chloe@mail.fr", 18));
        martin.ajouterContact(new Contact("David", "david@mail.fr", 17));

        Personne durand = new Personne("Durand", "Paul", "8 rue Nationale, Lille");
        durand.ajouterContact(new Contact("Emma", "emma@mail.fr", 4));

        Personne bernard = new Personne("Bernard", "Sophie", "5 quai de la Fosse, Nantes");
        Personne petit = new Personne("Petit", "Lucas", "20 cours Victor Hugo, Bordeaux");

        // la cascade enregistre aussi les contacts
        personnes.saveAll(List.of(dupont, martin, durand, bernard, petit));
    }
}

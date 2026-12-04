package com.example.demo;

import com.example.demo.dao.ContactRepository;
import com.example.demo.dao.PersonneMoyenne;
import com.example.demo.dao.PersonneRepository;
import com.example.demo.entities.Contact;
import com.example.demo.entities.Personne;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Vérifie les requêtes du sujet sur une base H2 vide (DonneesInitiales n'est pas chargé ici). */
@DataJpaTest
class RepositoryTests {

    @Autowired
    PersonneRepository personnes;
    @Autowired
    ContactRepository contacts;

    Personne dupont, martin, bernard;

    @BeforeEach
    void donnees() {
        dupont = new Personne("Dupont", "Jean", "Paris");
        dupont.ajouterContact(new Contact("Alice", "alice@mail.fr", 15));
        dupont.ajouterContact(new Contact("Bruno", "bruno@mail.fr", 8));
        martin = new Personne("Martin", "Claire", "Lyon");
        martin.ajouterContact(new Contact("Chloe", "chloe@mail.fr", 18));
        bernard = new Personne("Bernard", "Sophie", "Nantes");
        personnes.saveAll(List.of(dupont, martin, bernard));
    }

    @Test
    void contactsMalNotesEtParNote() {
        assertThat(contacts.findByNoteLessThanOrderByNoteAsc(10)).extracting(Contact::getEmail)
                .containsExactly("bruno@mail.fr");
        assertThat(contacts.findByNoteOrderByEmailAsc(18)).extracting(Contact::getEmail)
                .containsExactly("chloe@mail.fr");
    }

    @Test
    void proprietaireDUnContact() {
        assertThat(personnes.findDistinctByContactsEmail("bruno@mail.fr")).extracting(Personne::getNom)
                .containsExactly("Dupont");
        assertThat(personnes.findDistinctByContactsEmail("inconnu@mail.fr")).isEmpty();
    }

    @Test
    void personnesSansContact() {
        assertThat(personnes.findByContactsIsEmptyOrderByNomAsc()).extracting(Personne::getNom)
                .containsExactly("Bernard");
    }

    @Test
    void meilleureMoyenne() {
        List<PersonneMoyenne> moyennes = personnes.moyennesDesNotes();
        // Martin : 18 ; Dupont : (15 + 8) / 2 = 11.5 ; Bernard n'a pas de contact
        assertThat(moyennes).hasSize(2);
        assertThat(moyennes.get(0).personne().getNom()).isEqualTo("Martin");
        assertThat(moyennes.get(0).moyenne()).isEqualTo(18.0);
        assertThat(moyennes.get(1).moyenne()).isEqualTo(11.5);
    }

    @Test
    void supprimerUnePersonneSupprimeSesContacts() {
        personnes.delete(dupont);
        personnes.flush();
        assertThat(contacts.count()).isEqualTo(1);
    }

    @Test
    void lEmailIdentifieLeContact() {
        assertThat(contacts.findById("alice@mail.fr")).get().extracting(Contact::getNom).isEqualTo("Alice");
    }
}

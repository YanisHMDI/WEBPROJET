package com.example.demo;

import com.example.demo.dao.ContactRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Parcours des pages avec les données de DonneesInitiales. */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class ContactApplicationTests {

    @Autowired
    MockMvc mvc;
    @Autowired
    ContactRepository contacts;

    @Test
    void accueilAvecBarreDeNavigation() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("class=\"navbar\"")))
                .andExpect(content().string(containsString("Contacts mal notés")));
    }

    @Test
    void listeDesContacts() throws Exception {
        mvc.perform(get("/contacts")).andExpect(status().isOk())
                .andExpect(content().string(containsString("alice@mail.fr")))
                .andExpect(content().string(containsString("emma@mail.fr")));
    }

    @Test
    void ajoutPuisRedirection() throws Exception {
        mvc.perform(post("/save").param("nom", "Zoé").param("email", "Zoe@Mail.fr")
                        .param("note", "12").param("personneId", "1"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/contacts"))
                .andExpect(flash().attribute("message", containsString("ajouté")));
        assertThat(contacts.findById("zoe@mail.fr")).isPresent();
    }

    @Test
    void ajoutDUnEmailDejaUtiliseRefuse() throws Exception {
        mvc.perform(post("/save").param("nom", "Autre").param("email", "alice@mail.fr")
                        .param("note", "3").param("personneId", "2"))
                .andExpect(redirectedUrl("/ajout"))
                .andExpect(flash().attribute("erreur", containsString("déjà")));
        assertThat(contacts.findById("alice@mail.fr").get().getNote()).isEqualTo(15);
    }

    @Test
    void noteInvalideRefusee() throws Exception {
        mvc.perform(post("/save").param("nom", "X").param("email", "x@mail.fr")
                        .param("note", "abc").param("personneId", "1"))
                .andExpect(flash().attribute("erreur", containsString("nombre")));
    }

    @Test
    void modificationDUnContact() throws Exception {
        mvc.perform(post("/save").param("nom", "Alice B").param("email", "alice@mail.fr")
                        .param("note", "19").param("personneId", "2").param("modification", "true"))
                .andExpect(redirectedUrl("/contacts"));
        assertThat(contacts.findById("alice@mail.fr").get().getNote()).isEqualTo(19);
        assertThat(contacts.findById("alice@mail.fr").get().getPersonne().getNom()).isEqualTo("Martin");
    }

    @Test
    void suppressionDUnContact() throws Exception {
        mvc.perform(post("/deleteSave").param("email", "bruno@mail.fr")).andExpect(redirectedUrl("/delete"));
        assertThat(contacts.findById("bruno@mail.fr")).isEmpty();
    }

    @Test
    void recherches() throws Exception {
        mvc.perform(get("/contacts/mal-notes")).andExpect(content().string(containsString("bruno@mail.fr")))
                .andExpect(content().string(containsString("emma@mail.fr")))
                .andExpect(content().string(not(containsString("chloe@mail.fr"))));
        mvc.perform(get("/contacts/note?note=17")).andExpect(content().string(containsString("david@mail.fr")))
                .andExpect(content().string(not(containsString("alice@mail.fr"))));
        mvc.perform(get("/contacts/proprietaire?email=emma@mail.fr"))
                .andExpect(content().string(containsString("Durand")));
        mvc.perform(get("/contacts/proprietaire?email=inconnu@mail.fr")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Aucun contact")));
        mvc.perform(get("/personnes/sans-contact")).andExpect(content().string(containsString("Bernard")))
                .andExpect(content().string(containsString("Petit")))
                .andExpect(content().string(not(containsString("Dupont"))));
        mvc.perform(get("/personnes/meilleure-moyenne")).andExpect(model().attribute("meilleures",
                org.hamcrest.Matchers.hasSize(1))).andExpect(content().string(
                org.hamcrest.Matchers.anyOf(containsString("17,50"), containsString("17.50"))));
    }

    @Test
    void crudPersonne() throws Exception {
        mvc.perform(post("/personnes/save").param("nom", "Leroy").param("prenom", "Anna").param("adresse", "Metz"))
                .andExpect(redirectedUrl("/personnes"));
        mvc.perform(get("/personnes")).andExpect(content().string(containsString("Leroy")));
        mvc.perform(post("/personnes/save").param("id", "6").param("nom", "Leroy-Blanc"))
                .andExpect(redirectedUrl("/personnes"));
        mvc.perform(get("/personnes/6")).andExpect(content().string(containsString("Leroy-Blanc")));
        mvc.perform(post("/personnes/supprimer").param("id", "1")).andExpect(redirectedUrl("/personnes"));
        assertThat(contacts.findById("alice@mail.fr")).isEmpty();
    }
}

package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Tp3ApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void lesUrlsSontPrefixeesParLeControleur() throws Exception {
        mvc.perform(get("/etudiant/")).andExpect(view().name("homeEtudiant"));
        mvc.perform(get("/etudiant/ajout")).andExpect(view().name("etudiant/ajout"))
                .andExpect(content().string(containsString("Ajout d'un étudiant")));
        mvc.perform(get("/etudiant/supp")).andExpect(view().name("etudiant/supp"));
        mvc.perform(get("/matiere/")).andExpect(view().name("homeMatiere"));
        mvc.perform(get("/matiere/ajout")).andExpect(view().name("matiere/ajout"));
        mvc.perform(get("/matiere/supp")).andExpect(view().name("matiere/supp"));
    }

    @Test
    void sansSlashFinalLaPageNExistePas() throws Exception {
        // Depuis Spring Boot 3, /etudiant et /etudiant/ sont deux URL différentes
        mvc.perform(get("/etudiant")).andExpect(status().isNotFound());
    }
}

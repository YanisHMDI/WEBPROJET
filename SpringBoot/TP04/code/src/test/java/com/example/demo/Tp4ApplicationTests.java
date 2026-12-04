package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class Tp4ApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void leFormulaireEnvoieLeNomEnMajuscules() throws Exception {
        mvc.perform(post("/affiche").param("nom", "alice"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("nom", "ALICE"))
                .andExpect(content().string(containsString("ALICE")));
    }

    @Test
    void leParametrePeutAussiVenirDeLUrl() throws Exception {
        mvc.perform(get("/affiche?nom=bob")).andExpect(model().attribute("nom", "BOB"));
    }

    @Test
    void sansNomLaRequeteEstRefusee() throws Exception {
        mvc.perform(post("/affiche")).andExpect(status().isBadRequest());
    }
}

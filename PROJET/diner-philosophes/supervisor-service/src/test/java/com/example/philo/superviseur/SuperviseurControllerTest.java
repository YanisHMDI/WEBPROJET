package com.example.philo.superviseur;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(SuperviseurController.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)   // tables neuves pour chaque test
class SuperviseurControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void uneFourchetteALaFois() throws Exception {
        mvc.perform(get("/naif/fourchettes/2")).andExpect(content().string("true"));
        mvc.perform(post("/naif/fourchettes/2/prendre?philosophe=1")).andExpect(status().isOk());
        mvc.perform(get("/naif/fourchettes/2")).andExpect(content().string("false"));
        mvc.perform(get("/etat")).andExpect(jsonPath("$.naif[2]").value(1));
    }

    @Test
    void lesDeuxFourchettesEnsemble() throws Exception {
        mvc.perform(post("/paire/demande?philosophe=0")).andExpect(jsonPath("$.accorde").value(true));
        mvc.perform(post("/paire/demande?philosophe=1")).andExpect(jsonPath("$.accorde").value(false));
        mvc.perform(post("/paire/liberation?philosophe=0")).andExpect(status().isOk());
        mvc.perform(post("/paire/demande?philosophe=1")).andExpect(jsonPath("$.accorde").value(true));
        mvc.perform(get("/etat")).andExpect(jsonPath("$.paires[1]").value(1)).andExpect(jsonPath("$.verrou").value(true));
    }

    @Test
    void philosopheInconnu() throws Exception {
        mvc.perform(post("/paire/demande?philosophe=9"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").value("philosophe inconnu : 9"));
    }
}

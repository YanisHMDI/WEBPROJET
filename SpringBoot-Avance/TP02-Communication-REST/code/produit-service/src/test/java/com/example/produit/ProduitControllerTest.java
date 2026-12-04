package com.example.produit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProduitController.class)
class ProduitControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void produitExistant() throws Exception {
        mvc.perform(get("/produits/1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nom").value("Ordinateur"))
                .andExpect(jsonPath("$.prix").value(1200.0));
    }

    @Test
    void produitInconnu() throws Exception {
        mvc.perform(get("/produits/99")).andExpect(status().isNotFound());
    }

    @Test
    void creationPuisLecture() throws Exception {
        String json = "{\"id\":4,\"nom\":\"Telephone\",\"prix\":800}";
        mvc.perform(post("/produits").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.nom").value("Telephone"));
        mvc.perform(get("/produits/4")).andExpect(jsonPath("$.prix").value(800.0));
        mvc.perform(post("/produits").contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isConflict());
    }
}

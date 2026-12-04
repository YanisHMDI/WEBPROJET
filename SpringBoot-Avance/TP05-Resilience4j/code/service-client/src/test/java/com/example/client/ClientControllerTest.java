package com.example.client;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ClientController.class)
class ClientControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void renvoieLeClient() throws Exception {
        mvc.perform(get("/clients/1")).andExpect(jsonPath("$.id").value(1)).andExpect(jsonPath("$.nom").value("Alice"));
    }

    @Test
    void latenceReglable() throws Exception {
        mvc.perform(post("/admin/latence?ms=0")).andExpect(jsonPath("$.latenceMs").value(0));
    }
}

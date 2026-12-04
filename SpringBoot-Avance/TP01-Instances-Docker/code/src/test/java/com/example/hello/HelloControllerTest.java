package com.example.hello;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(HelloController.class)
class HelloControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void helloAvecUnNom() throws Exception {
        mvc.perform(get("/hello?name=Alice")).andExpect(status().isOk()).andExpect(content().string("Hello Alice!"));
    }

    @Test
    void helloSansNom() throws Exception {
        mvc.perform(get("/hello")).andExpect(content().string("Hello World!"));
    }

    @Test
    void instanceDonneLePort() throws Exception {
        mvc.perform(get("/instance")).andExpect(jsonPath("$.port").value(8080));
    }
}

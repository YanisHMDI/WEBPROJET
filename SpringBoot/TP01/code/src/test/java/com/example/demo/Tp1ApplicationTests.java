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
class Tp1ApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void chaqueUrlAfficheSaPage() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"))
                .andExpect(content().string(containsString("Main Page")));
        mvc.perform(get("/hello")).andExpect(view().name("hello"))
                .andExpect(content().string(containsString("Hello!!!!")));
        mvc.perform(get("/bye")).andExpect(view().name("bye"))
                .andExpect(content().string(containsString("Bye!!!!")));
    }

    @Test
    void urlInconnueRenvoie404() throws Exception {
        mvc.perform(get("/inconnue")).andExpect(status().isNotFound());
    }
}

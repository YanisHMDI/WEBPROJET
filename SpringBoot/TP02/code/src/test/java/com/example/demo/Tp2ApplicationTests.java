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
class Tp2ApplicationTests {

    @Autowired
    MockMvc mvc;

    @Test
    void accueilProposeLesDeuxLiens() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"page1\"")))
                .andExpect(content().string(containsString("href=\"page2\"")));
    }

    @Test
    void chaquePageRevientALAccueil() throws Exception {
        for (String page : new String[] {"/page1", "/page2"}) {
            mvc.perform(get(page)).andExpect(status().isOk())
                    .andExpect(content().string(containsString("href=\"/\"")));
        }
    }
}

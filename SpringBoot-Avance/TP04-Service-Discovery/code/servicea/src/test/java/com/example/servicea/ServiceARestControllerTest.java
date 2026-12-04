package com.example.servicea;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

@WebMvcTest(value = ServiceARestController.class, properties = "eureka.client.enabled=false")
class ServiceARestControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void helloWorld() throws Exception {
        mvc.perform(get("/helloWorld")).andExpect(content().string("Hello world from Service A (port 8081)!"));
    }
}

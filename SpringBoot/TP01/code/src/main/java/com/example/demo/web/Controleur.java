package com.example.demo.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Chaque méthode renvoie un nom de vue : Thymeleaf cherche alors
 * src/main/resources/templates/<nom>.html
 */
@Controller
public class Controleur {

    @RequestMapping("/")
    String index() {
        return "index";
    }

    @RequestMapping("/hello")
    String hello() {
        return "hello";
    }

    @RequestMapping("/bye")
    String bye() {
        return "bye";
    }
}

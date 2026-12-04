package com.example.demo.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/** Contrôleur principal : seulement la page d'accueil. */
@Controller
public class Controleur {

    @RequestMapping("/")
    public String index() {
        return "index";
    }
}

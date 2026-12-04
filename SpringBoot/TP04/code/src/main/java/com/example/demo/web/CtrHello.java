package com.example.demo.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class CtrHello {

    @RequestMapping("/")
    public String index() {
        return "index";
    }

    /**
     * @RequestParam lit le champ "nom" envoyé par le formulaire (ou ?nom=... dans l'URL).
     * Model transporte les données du contrôleur vers la vue.
     */
    @RequestMapping("/affiche")
    public String affiche(Model model, @RequestParam(name = "nom") String nom) {
        nom = nom.toUpperCase();
        model.addAttribute("nom", nom);
        System.out.println(nom);
        return "hello";
    }
}

package com.example.demo.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Le @RequestMapping sur la classe sert de préfixe à toutes les méthodes :
 * /matiere/, /matiere/ajout et /matiere/supp.
 */
@Controller
@RequestMapping("/matiere")
public class CtrMatiere {

    @RequestMapping("/")
    public String index() {
        return "homeMatiere";
    }

    @RequestMapping("/ajout")
    public String ajout() {
        return "matiere/ajout";
    }

    @RequestMapping("/supp")
    public String supp() {
        return "matiere/supp";
    }
}

package com.example.demo.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Le @RequestMapping sur la classe sert de préfixe à toutes les méthodes :
 * /etudiant/, /etudiant/ajout et /etudiant/supp.
 */
@Controller
@RequestMapping("/etudiant")
public class CtrEtudiant {

    @RequestMapping("/")
    public String index() {
        return "homeEtudiant";
    }

    @RequestMapping("/ajout")
    public String ajout() {
        return "etudiant/ajout";
    }

    @RequestMapping("/supp")
    public String supp() {
        return "etudiant/supp";
    }
}

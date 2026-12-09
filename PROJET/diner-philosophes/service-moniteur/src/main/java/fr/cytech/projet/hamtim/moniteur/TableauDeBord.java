package fr.cytech.projet.hamtim.moniteur;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Controller
public class TableauDeBord {

    private static final Map<String, String> PARTIES = Map.of(
            "GATES", "Partie 1 : philosophes gâtés",
            "NAIF", "Partie 2 : superviseur naïf",
            "PAIRE", "Parties 3.1 / 3.2 : superviseur, deux fourchettes à la fois",
            "JETONS", "Partie 3.3 : protocole distribué par jetons",
            "ZOOKEEPER", "Partie 3.4 : verrous ZooKeeper");

    private final Moniteur moniteur;

    public TableauDeBord(Moniteur moniteur) {
        this.moniteur = moniteur;
    }

    /** Tableau de bord (Thymeleaf), rafraîchi chaque seconde par le navigateur. */
    @GetMapping("/")
    public String tableauDeBord(Model model) {
        List<Evenement> historique = moniteur.historique();
        List<Moniteur.Conflit> conflits = new ArrayList<>(moniteur.conflits());
        Collections.reverse(conflits);
        model.addAttribute("partie", PARTIES.getOrDefault(moniteur.mode(), "en attente des philosophes"));
        model.addAttribute("recus", moniteur.recus());
        model.addAttribute("philosophes", moniteur.philosophes());
        model.addAttribute("nbConflits", conflits.size());
        model.addAttribute("conflits", conflits.subList(0, Math.min(10, conflits.size())));
        model.addAttribute("historique", historique.subList(Math.max(0, historique.size() - 40), historique.size()));
        return "tableau-de-bord";
    }

    /** Le même état en JSON (scripts, tests). */
    @GetMapping("/api/etat")
    @ResponseBody
    public Map<String, Object> etat() {
        return Map.of("mode", moniteur.mode(), "evenementsRecus", moniteur.recus(),
                "philosophes", moniteur.philosophes(), "conflits", moniteur.conflits());
    }

    @GetMapping("/api/historique")
    @ResponseBody
    public List<Evenement> historique() {
        return moniteur.historique();
    }
}

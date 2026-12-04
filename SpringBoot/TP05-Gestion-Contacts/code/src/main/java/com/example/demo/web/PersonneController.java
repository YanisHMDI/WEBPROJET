package com.example.demo.web;

import com.example.demo.dao.PersonneMoyenne;
import com.example.demo.dao.PersonneRepository;
import com.example.demo.entities.Personne;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

/** Pages des personnes : CRUD et requêtes demandées par le sujet. */
@Controller
@RequestMapping("/personnes")
public class PersonneController {

    private final PersonneRepository personneRepository;

    public PersonneController(PersonneRepository personneRepository) {
        this.personneRepository = personneRepository;
    }

    @GetMapping
    public String liste(Model model) {
        model.addAttribute("titre", "Liste des personnes");
        model.addAttribute("personnes", personneRepository.findAll());
        return "personnes/liste";
    }

    @GetMapping("/{id}")
    public String fiche(@PathVariable Integer id, Model model, RedirectAttributes flash) {
        Optional<Personne> personne = personneRepository.findById(id);
        if (personne.isEmpty()) {
            flash.addFlashAttribute("erreur", "Personne introuvable.");
            return "redirect:/personnes";
        }
        model.addAttribute("personne", personne.get());
        return "personnes/fiche";
    }

    @GetMapping("/ajout")
    public String ajout(Model model) {
        model.addAttribute("personne", new Personne());
        return "personnes/form";
    }

    @GetMapping("/modifier")
    public String modifier(@RequestParam Integer id, Model model, RedirectAttributes flash) {
        Optional<Personne> personne = personneRepository.findById(id);
        if (personne.isEmpty()) {
            flash.addFlashAttribute("erreur", "Personne introuvable.");
            return "redirect:/personnes";
        }
        model.addAttribute("personne", personne.get());
        return "personnes/form";
    }

    /** Ajout (id vide) ou modification (id rempli). */
    @PostMapping("/save")
    public String save(@RequestParam(required = false) Integer id, @RequestParam String nom,
                       @RequestParam(defaultValue = "") String prenom,
                       @RequestParam(defaultValue = "") String adresse, RedirectAttributes flash) {
        if (nom.isBlank()) {
            flash.addFlashAttribute("erreur", "Le nom est obligatoire.");
            return id == null ? "redirect:/personnes/ajout" : "redirect:/personnes/modifier?id=" + id;
        }
        Personne personne = id == null ? new Personne() : personneRepository.findById(id).orElse(null);
        if (personne == null) {
            flash.addFlashAttribute("erreur", "Personne introuvable.");
            return "redirect:/personnes";
        }
        personne.setNom(nom.trim());
        personne.setPrenom(prenom.trim());
        personne.setAdresse(adresse.trim());
        personneRepository.save(personne);
        flash.addFlashAttribute("message", personne.getPrenom() + " " + personne.getNom()
                + (id == null ? " ajouté(e)." : " modifié(e)."));
        return "redirect:/personnes";
    }

    @PostMapping("/supprimer")
    public String supprimer(@RequestParam Integer id, RedirectAttributes flash) {
        Optional<Personne> personne = personneRepository.findById(id);
        if (personne.isPresent()) {
            int nb = personne.get().getContacts().size();
            personneRepository.delete(personne.get()); // cascade : ses contacts sont supprimés aussi
            flash.addFlashAttribute("message", "Personne supprimée avec ses " + nb + " contact(s).");
        } else {
            flash.addFlashAttribute("erreur", "Personne introuvable.");
        }
        return "redirect:/personnes";
    }

    @GetMapping("/sans-contact")
    public String sansContact(Model model) {
        model.addAttribute("titre", "Personnes sans aucun contact");
        model.addAttribute("personnes", personneRepository.findByContactsIsEmptyOrderByNomAsc());
        return "personnes/liste";
    }

    /** La ou les personnes (en cas d'égalité) dont les contacts ont la meilleure moyenne. */
    @GetMapping("/meilleure-moyenne")
    public String meilleureMoyenne(Model model) {
        List<PersonneMoyenne> moyennes = personneRepository.moyennesDesNotes();
        List<PersonneMoyenne> meilleures = moyennes.isEmpty() ? List.of()
                : moyennes.stream().filter(m -> m.moyenne().equals(moyennes.get(0).moyenne())).toList();
        model.addAttribute("meilleures", meilleures);
        model.addAttribute("moyennes", moyennes);
        return "personnes/meilleure-moyenne";
    }
}

package com.example.demo.web;

import com.example.demo.dao.ContactRepository;
import com.example.demo.dao.PersonneRepository;
import com.example.demo.entities.Contact;
import com.example.demo.entities.Personne;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

/** Pages des contacts : liste, ajout, modification, suppression et recherches. */
@Controller
public class Ctr {

    /** Seuil par défaut d'un contact « mal noté » (note sur 20). */
    static final int SEUIL_MAL_NOTE = 10;

    private final ContactRepository contactRepository;
    private final PersonneRepository personneRepository;

    // injection par constructeur : équivalent à @Autowired sur le champ, mais testable et final
    public Ctr(ContactRepository contactRepository, PersonneRepository personneRepository) {
        this.contactRepository = contactRepository;
        this.personneRepository = personneRepository;
    }

    @GetMapping("/")
    public String index() {
        return "index";
    }

    @GetMapping("/contacts")
    public String contacts(Model model) {
        return liste(model, "Liste des contacts", contactRepository.findAll());
    }

    @GetMapping("/ajout")
    public String ajout(Model model) {
        model.addAttribute("contact", new Contact());
        model.addAttribute("personnes", personneRepository.findAll());
        model.addAttribute("modification", false);
        return "add";
    }

    @GetMapping("/contacts/modifier")
    public String modifier(@RequestParam String email, Model model, RedirectAttributes flash) {
        Optional<Contact> contact = contactRepository.findById(email);
        if (contact.isEmpty()) {
            flash.addFlashAttribute("erreur", "Aucun contact avec l'e-mail " + email);
            return "redirect:/contacts";
        }
        model.addAttribute("contact", contact.get());
        model.addAttribute("personnes", personneRepository.findAll());
        model.addAttribute("modification", true);
        return "add";
    }

    /** Ajout ou modification d'un contact. On redirige ensuite (Post/Redirect/Get). */
    @PostMapping("/save")
    public String save(@RequestParam String nom, @RequestParam String email, @RequestParam String note,
                       @RequestParam Integer personneId,
                       @RequestParam(defaultValue = "false") boolean modification,
                       RedirectAttributes flash) {
        email = email.trim().toLowerCase();
        int valeur;
        try {
            valeur = Integer.parseInt(note.trim());
        } catch (NumberFormatException e) {
            flash.addFlashAttribute("erreur", "La note doit être un nombre entier.");
            return modification ? "redirect:/contacts/modifier?email=" + email : "redirect:/ajout";
        }
        if (valeur < 0 || valeur > 20) {
            flash.addFlashAttribute("erreur", "La note doit être comprise entre 0 et 20.");
            return modification ? "redirect:/contacts/modifier?email=" + email : "redirect:/ajout";
        }
        if (!modification && contactRepository.existsById(email)) {
            // sans ce contrôle, save() écraserait silencieusement le contact existant
            flash.addFlashAttribute("erreur", "Un contact utilise déjà l'e-mail " + email + ".");
            return "redirect:/ajout";
        }
        Optional<Personne> personne = personneRepository.findById(personneId);
        if (personne.isEmpty()) {
            flash.addFlashAttribute("erreur", "Personne introuvable.");
            return "redirect:/ajout";
        }
        Contact contact = contactRepository.findById(email).orElseGet(Contact::new);
        contact.setEmail(email);
        contact.setNom(nom.trim());
        contact.setNote(valeur);
        contact.setPersonne(personne.get());
        contactRepository.save(contact);
        flash.addFlashAttribute("message", "Contact " + email + (modification ? " modifié." : " ajouté."));
        return "redirect:/contacts";
    }

    @GetMapping("/delete")
    public String delete() {
        return "delete";
    }

    @PostMapping("/deleteSave")
    public String deleteSave(@RequestParam String email, RedirectAttributes flash) {
        email = email.trim().toLowerCase();
        Optional<Contact> contact = contactRepository.findById(email);
        if (contact.isPresent()) {
            // on retire le contact de la liste de sa personne : orphanRemoval fait le DELETE
            Personne personne = contact.get().getPersonne();
            personne.getContacts().remove(contact.get());
            personneRepository.save(personne);
            flash.addFlashAttribute("message", "Contact " + email + " supprimé.");
        } else {
            flash.addFlashAttribute("erreur", "Aucun contact avec l'e-mail " + email + ".");
        }
        return "redirect:/delete";
    }

    @GetMapping("/contacts/mal-notes")
    public String malNotes(@RequestParam(defaultValue = "" + SEUIL_MAL_NOTE) int seuil, Model model) {
        model.addAttribute("seuil", seuil);
        return liste(model, "Contacts mal notés (note < " + seuil + ")",
                contactRepository.findByNoteLessThanOrderByNoteAsc(seuil));
    }

    @GetMapping("/contacts/note")
    public String parNote(@RequestParam(required = false) Integer note, Model model) {
        if (note == null) {
            return liste(model, "Recherche par note", List.of());
        }
        model.addAttribute("note", note);
        return liste(model, "Contacts ayant la note " + note, contactRepository.findByNoteOrderByEmailAsc(note));
    }

    /** Affiche la personne qui possède le contact donné. */
    @GetMapping("/contacts/proprietaire")
    public String proprietaire(@RequestParam(required = false) String email, Model model) {
        model.addAttribute("email", email);
        if (email != null && !email.isBlank()) {
            List<Personne> trouvees = personneRepository.findDistinctByContactsEmail(email.trim().toLowerCase());
            model.addAttribute("personne", trouvees.isEmpty() ? null : trouvees.get(0));
            model.addAttribute("recherche", true);
        }
        return "personnes/proprietaire";
    }

    private String liste(Model model, String titre, List<Contact> contacts) {
        model.addAttribute("titre", titre);
        model.addAttribute("contacts", contacts);
        return "liste";
    }
}

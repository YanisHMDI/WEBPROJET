package com.example.demo.entities;

import jakarta.persistence.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Une personne possède 0 ou plusieurs contacts (relation 1 — 0..*).
 * Supprimer une personne supprime ses contacts (cascade + orphanRemoval).
 */
@Entity
public class Personne implements Serializable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false)
    private String nom;

    private String prenom;

    private String adresse;

    @OneToMany(mappedBy = "personne", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("email")
    private List<Contact> contacts = new ArrayList<>();

    public Personne() {
    }

    public Personne(String nom, String prenom, String adresse) {
        this.nom = nom;
        this.prenom = prenom;
        this.adresse = adresse;
    }

    /** Garde les deux côtés de la relation cohérents. */
    public void ajouterContact(Contact contact) {
        contacts.add(contact);
        contact.setPersonne(this);
    }

    public double moyenneDesNotes() {
        return contacts.stream().mapToInt(Contact::getNote).average().orElse(0);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public List<Contact> getContacts() { return contacts; }

    @Override
    public String toString() {
        return "Personne [id=" + id + ", nom=" + nom + ", prenom=" + prenom + ", adresse=" + adresse + "]";
    }
}

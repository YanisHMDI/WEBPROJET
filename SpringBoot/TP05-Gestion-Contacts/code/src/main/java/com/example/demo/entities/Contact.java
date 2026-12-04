package com.example.demo.entities;

import jakarta.persistence.*;

import java.io.Serializable;

/**
 * Un contact est identifié par son e-mail, unique en base : l'e-mail est la clé primaire.
 * Chaque contact appartient à exactement une personne.
 */
@Entity
public class Contact implements Serializable {

    @Id
    private String email;

    private String nom;

    private int note;

    @ManyToOne(optional = false)
    @JoinColumn(name = "personne_id")
    private Personne personne;

    public Contact() {
    }

    public Contact(String nom, String email, int note) {
        this.nom = nom;
        this.email = email;
        this.note = note;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public int getNote() { return note; }
    public void setNote(int note) { this.note = note; }
    public Personne getPersonne() { return personne; }
    public void setPersonne(Personne personne) { this.personne = personne; }

    @Override
    public String toString() {
        return "Contact [email=" + email + ", nom=" + nom + ", note=" + note + "]";
    }
}

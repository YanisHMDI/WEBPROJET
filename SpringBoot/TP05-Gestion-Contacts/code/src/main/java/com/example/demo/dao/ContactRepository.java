package com.example.demo.dao;

import com.example.demo.entities.Contact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * JpaRepository fournit déjà findAll, findById, save, deleteById...
 * Les autres méthodes sont générées à partir de leur nom (requêtes dérivées).
 */
public interface ContactRepository extends JpaRepository<Contact, String> {

    /** Contacts « mal notés » : note strictement inférieure au seuil. */
    List<Contact> findByNoteLessThanOrderByNoteAsc(int seuil);

    /** Contacts ayant exactement cette note. */
    List<Contact> findByNoteOrderByEmailAsc(int note);
}

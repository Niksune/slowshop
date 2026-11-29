package fr.formation.slowshop.web;

/** Ressource introuvable : traduit en HTTP 404. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}

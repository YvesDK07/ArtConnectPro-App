package com.project.artconnect.dao;

import com.project.artconnect.model.Review;

import java.util.List;

/**
 * DAO pour les avis laisses par les membres sur les oeuvres.
 *
 * Identite : un avis est uniquement identifie par le couple
 * (member, artwork) - contrainte UNIQUE en base. Le DAO travaille
 * donc avec le mail du membre et le titre de l'oeuvre, sans exposer
 * d'id_review numerique.
 */
public interface ReviewDao {

    /**
     * Cree un avis. Le Review doit contenir un reviewer (avec email)
     * et un artwork (avec titre). La contrainte UNIQUE (id_member,
     * id_artwork) interdit un second avis du meme membre sur la
     * meme oeuvre ; la SQLException correspondante remonte comme
     * RuntimeException.
     */
    void save(Review review);

    /** Supprime l'avis du membre sur l'oeuvre, s'il existe. */
    void delete(String memberEmail, String artworkTitle);

    /** Tous les avis d'une oeuvre, du plus recent au plus ancien. */
    List<Review> findByArtworkTitle(String artworkTitle);
}

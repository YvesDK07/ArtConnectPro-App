package com.project.artconnect.dao;

import com.project.artconnect.model.Artwork;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object pour l'entite Artwork.
 */
public interface ArtworkDao {

    List<Artwork> findAll();

    Optional<Artwork> findByTitle(String title);

    List<Artwork> findByArtistName(String artistName);

    void save(Artwork artwork);

    void update(Artwork artwork);

    void delete(String title);
}

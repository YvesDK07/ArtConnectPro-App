package com.project.artconnect.service;

import com.project.artconnect.model.Exhibition;
import com.project.artconnect.model.Gallery;

import java.util.List;
import java.util.Optional;

/**
 * Service expositions. Distinct de GalleryService car le cas
 * d'utilisation "Organiser une exposition" (acteur Administrateur,
 * cf. rapport etape 1) est une operation propre, et le CRUD
 * exposition fait intervenir le couplage exposition <-> oeuvres
 * (table exhibition_artwork).
 */
public interface ExhibitionService {

    List<Exhibition> getAllExhibitions();

    Optional<Exhibition> getExhibitionByTitle(String title);

    List<Exhibition> getExhibitionsByGallery(Gallery gallery);

    void createExhibition(Exhibition exhibition);

    void updateExhibition(Exhibition exhibition);

    void deleteExhibition(String title);
}

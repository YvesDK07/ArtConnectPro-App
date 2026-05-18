package com.project.artconnect.service;

import com.project.artconnect.model.Exhibition;
import com.project.artconnect.model.Gallery;

import java.util.List;
import java.util.Optional;

/**
 * Service galeries. Couvre la consultation (utilisee par
 * GalleryController et DiscoverController) et le CRUD complet
 * (utilise par les ecrans d'administration et annonce dans le
 * rapport etape 1).
 */
public interface GalleryService {

    List<Gallery> getAllGalleries();

    Optional<Gallery> getGalleryByName(String name);

    List<Exhibition> getExhibitionsByGallery(Gallery gallery);

    void createGallery(Gallery gallery);

    void updateGallery(Gallery gallery);

    void deleteGallery(String name);
}

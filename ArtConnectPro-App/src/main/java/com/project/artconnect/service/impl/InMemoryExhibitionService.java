package com.project.artconnect.service.impl;

import com.project.artconnect.model.Exhibition;
import com.project.artconnect.model.Gallery;
import com.project.artconnect.service.ExhibitionService;
import com.project.artconnect.service.GalleryService;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Implementation InMemory de {@link ExhibitionService} : tres
 * simple, elle s'appuie sur le GalleryService (les expositions
 * sont stockees dans les Gallery via Gallery.exhibitions) plutot
 * que de maintenir une seconde collection.
 */
public class InMemoryExhibitionService implements ExhibitionService {

    private final GalleryService galleryService;

    public InMemoryExhibitionService(GalleryService galleryService) {
        this.galleryService = galleryService;
    }

    @Override
    public List<Exhibition> getAllExhibitions() {
        List<Exhibition> all = new ArrayList<>();
        for (Gallery g : galleryService.getAllGalleries()) {
            all.addAll(g.getExhibitions());
        }
        return all;
    }

    @Override
    public Optional<Exhibition> getExhibitionByTitle(String title) {
        if (title == null) return Optional.empty();
        for (Exhibition e : getAllExhibitions()) {
            if (title.equals(e.getTitle())) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Exhibition> getExhibitionsByGallery(Gallery gallery) {
        if (gallery == null) return Collections.emptyList();
        return gallery.getExhibitions();
    }

    @Override
    public void createExhibition(Exhibition exhibition) {
        if (exhibition == null || exhibition.getGallery() == null) return;
        exhibition.getGallery().addExhibition(exhibition);
    }

    @Override
    public void updateExhibition(Exhibition exhibition) {
        // Pas de remplacement automatique : on suppose que l'appelant
        // a deja modifie l'objet Exhibition existant via reference Java.
    }

    @Override
    public void deleteExhibition(String title) {
        if (title == null) return;
        for (Gallery g : galleryService.getAllGalleries()) {
            g.getExhibitions().removeIf(e -> title.equals(e.getTitle()));
        }
    }
}

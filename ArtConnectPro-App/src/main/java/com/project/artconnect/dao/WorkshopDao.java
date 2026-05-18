package com.project.artconnect.dao;

import com.project.artconnect.model.Booking;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Workshop;

import java.util.List;
import java.util.Optional;

public interface WorkshopDao {

    List<Workshop> findAll();

    Optional<Workshop> findByTitle(String title);

    void save(Workshop workshop);

    void update(Workshop workshop);

    void delete(String title);

    /**
     * Inscrit un membre a un atelier. Doit creer une ligne 'booking'
     * et respecter les contraintes UNIQUE (member, workshop) ainsi
     * que la capacite maximale (verifiee par le trigger
     * trg_workshop_capacity_check de l'etape 3).
     */
    void bookWorkshop(Workshop workshop, CommunityMember member);

    List<Booking> findBookingsByMemberEmail(String memberEmail);
}

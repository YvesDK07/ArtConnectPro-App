package com.project.artconnect.service;

import com.project.artconnect.model.Booking;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Workshop;

import java.util.List;
import java.util.Optional;

/**
 * Service ateliers. Couvre la consultation, la reservation
 * (bookWorkshop) et le CRUD complet pour permettre a un artiste
 * d'animer un atelier (cf. cas d'utilisation Artiste, etape 1).
 */
public interface WorkshopService {

    List<Workshop> getAllWorkshops();

    Optional<Workshop> getWorkshopByTitle(String title);

    void bookWorkshop(Workshop workshop, CommunityMember member);

    List<Booking> getBookingsByMember(CommunityMember member);

    void createWorkshop(Workshop workshop);

    void updateWorkshop(Workshop workshop);

    void deleteWorkshop(String title);
}

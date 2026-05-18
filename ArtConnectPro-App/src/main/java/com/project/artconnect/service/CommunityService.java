package com.project.artconnect.service;

import com.project.artconnect.model.Artwork;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Review;

import java.util.List;
import java.util.Optional;

/**
 * Service communaute. Couvre la consultation des membres et de
 * leurs avis, le CRUD membres (administration), ainsi que la pose
 * d'un nouvel avis sur une oeuvre - fonctionnalite annoncee dans
 * le rapport etape 1 ("Laisser un avis/note sur une oeuvre").
 */
public interface CommunityService {

    List<CommunityMember> getAllMembers();

    Optional<CommunityMember> getMemberByName(String name);

    List<Review> getReviewsByMember(CommunityMember member);

    List<Review> getReviewsByArtwork(Artwork artwork);

    void createMember(CommunityMember member);

    void updateMember(CommunityMember member);

    void deleteMember(String email);

    void addReview(Review review);
}

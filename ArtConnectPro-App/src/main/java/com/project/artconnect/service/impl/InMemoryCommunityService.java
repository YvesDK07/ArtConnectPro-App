package com.project.artconnect.service.impl;

import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Review;
import com.project.artconnect.model.Artwork;
import com.project.artconnect.service.CommunityService;
import com.project.artconnect.service.ArtworkService;
import java.util.*;

public class InMemoryCommunityService implements CommunityService {
    private final Map<String, CommunityMember> members = new LinkedHashMap<>();

    public InMemoryCommunityService() {
    }

    public void initData(ArtworkService artworkService) {
        CommunityMember alice = addMember("Alice Wonderland", "alice@art.com", "Paris");
        CommunityMember bob = addMember("Bob Ross", "bob@happytrees.com", "London");
        CommunityMember charlie = addMember("Charlie Brown", "charlie@peanuts.com", "New York");

        addReview(alice, artworkService.getArtworkByTitle("Mona Lisa").orElse(null), 5, "Unbelievable detail!");
        addReview(bob, artworkService.getArtworkByTitle("Water Lilies").orElse(null), 4, "The colors are stunning.");
        addReview(charlie, artworkService.getArtworkByTitle("The Thinker").orElse(null), 5, "Deeply moving.");
    }

    private CommunityMember addMember(String name, String email, String city) {
        CommunityMember m = new CommunityMember(name, email);
        m.setCity(city);
        m.setMembershipType("Premium");
        members.put(name, m);
        return m;
    }

    private void addReview(CommunityMember member, Artwork artwork, int rating, String comment) {
        if (member == null || artwork == null)
            return;
        Review r = new Review(member, artwork, rating, comment);
        member.getReviews().add(r);
    }

    @Override
    public List<CommunityMember> getAllMembers() {
        return new ArrayList<>(members.values());
    }

    @Override
    public Optional<CommunityMember> getMemberByName(String name) {
        return Optional.ofNullable(members.get(name));
    }

    @Override
    public List<Review> getReviewsByMember(CommunityMember member) {
        if (member == null)
            return Collections.emptyList();
        return member.getReviews();
    }

    @Override
    public List<Review> getReviewsByArtwork(Artwork artwork) {
        if (artwork == null)
            return Collections.emptyList();
        List<Review> result = new ArrayList<>();
        for (CommunityMember m : members.values()) {
            for (Review r : m.getReviews()) {
                if (r.getArtwork() != null
                        && artwork.getTitle() != null
                        && artwork.getTitle().equals(r.getArtwork().getTitle())) {
                    result.add(r);
                }
            }
        }
        return result;
    }

    @Override
    public void createMember(CommunityMember member) {
        if (member != null && member.getName() != null) {
            members.put(member.getName(), member);
        }
    }

    @Override
    public void updateMember(CommunityMember member) {
        if (member != null && member.getName() != null
                && members.containsKey(member.getName())) {
            members.put(member.getName(), member);
        }
    }

    @Override
    public void deleteMember(String email) {
        if (email == null) return;
        members.values().removeIf(m -> email.equals(m.getEmail()));
    }

    @Override
    public void addReview(Review review) {
        if (review == null || review.getReviewer() == null
                || review.getArtwork() == null) {
            return;
        }
        review.getReviewer().getReviews().add(review);
    }
}

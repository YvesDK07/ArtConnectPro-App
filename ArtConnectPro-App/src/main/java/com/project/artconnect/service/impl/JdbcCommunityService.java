package com.project.artconnect.service.impl;

import com.project.artconnect.dao.CommunityMemberDao;
import com.project.artconnect.dao.ReviewDao;
import com.project.artconnect.model.Artwork;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Review;
import com.project.artconnect.persistence.JdbcCommunityMemberDao;
import com.project.artconnect.persistence.JdbcReviewDao;
import com.project.artconnect.service.CommunityService;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class JdbcCommunityService implements CommunityService {

    private final CommunityMemberDao memberDao;
    private final ReviewDao reviewDao;

    public JdbcCommunityService() {
        this(new JdbcCommunityMemberDao(), new JdbcReviewDao());
    }

    public JdbcCommunityService(CommunityMemberDao memberDao, ReviewDao reviewDao) {
        this.memberDao = memberDao;
        this.reviewDao = reviewDao;
    }

    @Override
    public List<CommunityMember> getAllMembers() {
        return memberDao.findAll();
    }

    @Override
    public Optional<CommunityMember> getMemberByName(String name) {
        return memberDao.findByName(name);
    }

    @Override
    public List<Review> getReviewsByMember(CommunityMember member) {
        if (member == null || member.getEmail() == null) {
            return Collections.emptyList();
        }
        return memberDao.findReviewsByMemberEmail(member.getEmail());
    }

    @Override
    public List<Review> getReviewsByArtwork(Artwork artwork) {
        if (artwork == null || artwork.getTitle() == null) {
            return Collections.emptyList();
        }
        return reviewDao.findByArtworkTitle(artwork.getTitle());
    }

    @Override
    public void createMember(CommunityMember member) {
        memberDao.save(member);
    }

    @Override
    public void updateMember(CommunityMember member) {
        memberDao.update(member);
    }

    @Override
    public void deleteMember(String email) {
        memberDao.delete(email);
    }

    @Override
    public void addReview(Review review) {
        // La contrainte UNIQUE et le trigger trg_review_no_self_artwork
        // controlent l'integrite cote SGBD.
        reviewDao.save(review);
    }
}

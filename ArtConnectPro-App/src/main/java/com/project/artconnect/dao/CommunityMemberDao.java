package com.project.artconnect.dao;

import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Review;

import java.util.List;
import java.util.Optional;

public interface CommunityMemberDao {

    List<CommunityMember> findAll();

    Optional<CommunityMember> findByEmail(String email);

    Optional<CommunityMember> findByName(String name);

    void save(CommunityMember member);

    void update(CommunityMember member);

    void delete(String email);

    List<Review> findReviewsByMemberEmail(String memberEmail);
}

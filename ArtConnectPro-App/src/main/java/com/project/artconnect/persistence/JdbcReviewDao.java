package com.project.artconnect.persistence;

import com.project.artconnect.dao.ReviewDao;
import com.project.artconnect.model.Artwork;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Review;
import com.project.artconnect.util.ConnectionManager;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Implementation JDBC de {@link ReviewDao}.
 *
 * Le INSERT resout les FK par sous-requetes WHERE email=? et
 * WHERE title=?, comme les autres DAO du projet : on ne manipule
 * pas les id_xxx au niveau Java.
 *
 * La contrainte UNIQUE(id_member, id_artwork) bloque toute tentative
 * de second avis du meme membre sur la meme oeuvre ; le trigger
 * trg_review_no_self_artwork interdit aussi a un artiste de noter
 * ses propres oeuvres.
 */
public class JdbcReviewDao implements ReviewDao {

    private static final String SQL_INSERT =
            "INSERT INTO review (id_member, id_artwork, rating, comment, review_date) "
                    + "SELECT m.id_member, a.id_artwork, ?, ?, ? "
                    + "FROM community_member m, artwork a "
                    + "WHERE m.email = ? AND a.title = ?";

    private static final String SQL_DELETE =
            "DELETE FROM review "
                    + "WHERE id_member  = (SELECT id_member  FROM community_member WHERE email = ?) "
                    + "  AND id_artwork = (SELECT id_artwork FROM artwork          WHERE title = ?)";

    private static final String SQL_FIND_BY_ARTWORK =
            "SELECT r.rating, r.comment, r.review_date, "
                    + "       m.name AS member_name, m.email AS member_email "
                    + "FROM review r "
                    + "JOIN community_member m ON m.id_member  = r.id_member "
                    + "JOIN artwork          a ON a.id_artwork = r.id_artwork "
                    + "WHERE a.title = ? "
                    + "ORDER BY r.review_date DESC";

    @Override
    public void save(Review review) {
        if (review.getReviewer() == null || review.getReviewer().getEmail() == null) {
            throw new IllegalArgumentException("Review sans reviewer.email : INSERT impossible");
        }
        if (review.getArtwork() == null || review.getArtwork().getTitle() == null) {
            throw new IllegalArgumentException("Review sans artwork.title : INSERT impossible");
        }
        LocalDate date = review.getReviewDate() != null ? review.getReviewDate() : LocalDate.now();

        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_INSERT)) {
            ps.setInt(1, review.getRating());
            ps.setString(2, review.getComment());
            ps.setDate(3, Date.valueOf(date));
            ps.setString(4, review.getReviewer().getEmail());
            ps.setString(5, review.getArtwork().getTitle());

            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new RuntimeException(
                        "Avis impossible : membre ou oeuvre introuvable.");
            }
        } catch (SQLException e) {
            // Contrainte UNIQUE (doublon) ou trigger
            // trg_review_no_self_artwork remonte naturellement ici.
            throw new RuntimeException(
                    "Avis refuse : " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String memberEmail, String artworkTitle) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_DELETE)) {
            ps.setString(1, memberEmail);
            ps.setString(2, artworkTitle);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur delete Review : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Review> findByArtworkTitle(String artworkTitle) {
        List<Review> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_ARTWORK)) {
            ps.setString(1, artworkTitle);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Review r = new Review();
                    r.setRating(rs.getInt("rating"));
                    r.setComment(rs.getString("comment"));
                    Date d = rs.getDate("review_date");
                    if (d != null) r.setReviewDate(d.toLocalDate());

                    CommunityMember m = new CommunityMember();
                    m.setName(rs.getString("member_name"));
                    m.setEmail(rs.getString("member_email"));
                    r.setReviewer(m);

                    Artwork a = new Artwork();
                    a.setTitle(artworkTitle);
                    r.setArtwork(a);

                    list.add(r);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByArtworkTitle Review : " + e.getMessage(), e);
        }
        return list;
    }
}

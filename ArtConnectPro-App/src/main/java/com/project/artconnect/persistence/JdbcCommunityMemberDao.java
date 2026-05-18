package com.project.artconnect.persistence;

import com.project.artconnect.dao.CommunityMemberDao;
import com.project.artconnect.model.Artwork;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Discipline;
import com.project.artconnect.model.Review;
import com.project.artconnect.util.ConnectionManager;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementation JDBC de {@link CommunityMemberDao}.
 *
 * Le membre est identifie par son email (UNIQUE en base). Les
 * disciplines favorites sont chargees via la jonction
 * 'member_discipline' et les reviews via la table 'review'.
 */
public class JdbcCommunityMemberDao implements CommunityMemberDao {

    private static final String COLS = "id_member, name, email, birth_year, phone, "
            + "city, membership_type";

    private static final String SQL_FIND_ALL =
            "SELECT " + COLS + " FROM community_member ORDER BY name";

    private static final String SQL_FIND_BY_EMAIL =
            "SELECT " + COLS + " FROM community_member WHERE email = ?";

    private static final String SQL_FIND_BY_NAME =
            "SELECT " + COLS + " FROM community_member WHERE name = ?";

    private static final String SQL_INSERT =
            "INSERT INTO community_member(name, email, birth_year, phone, city, membership_type) "
                    + "VALUES(?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE community_member SET name = ?, birth_year = ?, phone = ?, "
                    + "       city = ?, membership_type = ? WHERE email = ?";

    private static final String SQL_DELETE = "DELETE FROM community_member WHERE email = ?";

    private static final String SQL_DISCIPLINES_OF_MEMBER =
            "SELECT d.name FROM discipline d "
                    + "JOIN member_discipline md ON md.id_discipline = d.id_discipline "
                    + "WHERE md.id_member = ?";

    private static final String SQL_LINK_DISCIPLINE =
            "INSERT INTO member_discipline(id_member, id_discipline) "
                    + "SELECT ?, id_discipline FROM discipline WHERE name = ?";

    private static final String SQL_UNLINK_ALL_DISCIPLINES =
            "DELETE FROM member_discipline WHERE id_member = ?";

    private static final String SQL_REVIEWS_BY_MEMBER =
            "SELECT a.title AS artwork_title, r.rating, r.comment, r.review_date "
                    + "FROM review r "
                    + "JOIN artwork a ON a.id_artwork = r.id_artwork "
                    + "JOIN community_member m ON m.id_member = r.id_member "
                    + "WHERE m.email = ? ORDER BY r.review_date DESC";

    @Override
    public List<CommunityMember> findAll() {
        List<CommunityMember> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                CommunityMember m = mapRow(rs);
                loadDisciplines(cn, rs.getInt("id_member"), m);
                list.add(m);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll CommunityMember : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<CommunityMember> findByEmail(String email) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_EMAIL)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CommunityMember m = mapRow(rs);
                    loadDisciplines(cn, rs.getInt("id_member"), m);
                    return Optional.of(m);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByEmail CommunityMember : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public Optional<CommunityMember> findByName(String name) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_NAME)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    CommunityMember m = mapRow(rs);
                    loadDisciplines(cn, rs.getInt("id_member"), m);
                    return Optional.of(m);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByName CommunityMember : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public void save(CommunityMember member) {
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            int newId;
            try (PreparedStatement ps = cn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, member.getName());
                ps.setString(2, member.getEmail());
                if (member.getBirthYear() != null) {
                    ps.setInt(3, member.getBirthYear());
                } else {
                    ps.setNull(3, java.sql.Types.INTEGER);
                }
                ps.setString(4, member.getPhone());
                ps.setString(5, member.getCity());
                ps.setString(6, member.getMembershipType() != null
                        ? member.getMembershipType().toLowerCase() : "free");
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Aucun id_member genere");
                    }
                    newId = keys.getInt(1);
                }
            }

            linkDisciplines(cn, newId, member.getFavoriteDisciplines());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur save CommunityMember : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void update(CommunityMember member) {
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            try (PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)) {
                ps.setString(1, member.getName());
                if (member.getBirthYear() != null) {
                    ps.setInt(2, member.getBirthYear());
                } else {
                    ps.setNull(2, java.sql.Types.INTEGER);
                }
                ps.setString(3, member.getPhone());
                ps.setString(4, member.getCity());
                ps.setString(5, member.getMembershipType() != null
                        ? member.getMembershipType().toLowerCase() : "free");
                ps.setString(6, member.getEmail());
                ps.executeUpdate();
            }

            int id = idOf(cn, member.getEmail());
            try (PreparedStatement clear = cn.prepareStatement(SQL_UNLINK_ALL_DISCIPLINES)) {
                clear.setInt(1, id);
                clear.executeUpdate();
            }
            linkDisciplines(cn, id, member.getFavoriteDisciplines());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur update CommunityMember : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void delete(String email) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_DELETE)) {
            ps.setString(1, email);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur delete CommunityMember : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Review> findReviewsByMemberEmail(String memberEmail) {
        List<Review> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_REVIEWS_BY_MEMBER)) {
            ps.setString(1, memberEmail);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Artwork art = new Artwork();
                    art.setTitle(rs.getString("artwork_title"));
                    Review r = new Review();
                    r.setArtwork(art);
                    r.setRating(rs.getInt("rating"));
                    r.setComment(rs.getString("comment"));
                    Date rd = rs.getDate("review_date");
                    if (rd != null) {
                        r.setReviewDate(rd.toLocalDate());
                    }
                    list.add(r);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findReviewsByMemberEmail : " + e.getMessage(), e);
        }
        return list;
    }

    // ------------------------------------------------------------------

    private CommunityMember mapRow(ResultSet rs) throws SQLException {
        CommunityMember m = new CommunityMember();
        m.setName(rs.getString("name"));
        m.setEmail(rs.getString("email"));
        int by = rs.getInt("birth_year");
        m.setBirthYear(rs.wasNull() ? null : by);
        m.setPhone(rs.getString("phone"));
        m.setCity(rs.getString("city"));
        m.setMembershipType(rs.getString("membership_type"));
        return m;
    }

    private void loadDisciplines(Connection cn, int idMember, CommunityMember m) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_DISCIPLINES_OF_MEMBER)) {
            ps.setInt(1, idMember);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    m.getFavoriteDisciplines().add(new Discipline(rs.getString(1)));
                }
            }
        }
    }

    private void linkDisciplines(Connection cn, int idMember, List<Discipline> disciplines) throws SQLException {
        if (disciplines == null || disciplines.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = cn.prepareStatement(SQL_LINK_DISCIPLINE)) {
            for (Discipline d : disciplines) {
                ps.setInt(1, idMember);
                ps.setString(2, d.getName());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private int idOf(Connection cn, String email) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT id_member FROM community_member WHERE email = ?")) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Membre introuvable : " + email);
                }
                return rs.getInt(1);
            }
        }
    }

    private void rollback(Connection cn) {
        if (cn != null) {
            try { cn.rollback(); } catch (SQLException ignored) { }
        }
    }

    private void close(Connection cn) {
        if (cn != null) {
            try { cn.setAutoCommit(true); cn.close(); } catch (SQLException ignored) { }
        }
    }
}

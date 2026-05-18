package com.project.artconnect.persistence;

import com.project.artconnect.dao.ArtworkDao;
import com.project.artconnect.model.Artist;
import com.project.artconnect.model.Artwork;
import com.project.artconnect.model.ArtworkTag;
import com.project.artconnect.util.ConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementation JDBC de {@link ArtworkDao}.
 *
 * Une oeuvre est liee :
 * <ul>
 *   <li>via une cle etrangere id_artist a un Artist (table 'artwork');</li>
 *   <li>via la table de jonction 'artwork_has_tag' a 0..n ArtworkTag.</li>
 * </ul>
 *
 * Pour reconstruire le graphe d'objets cote Java, chaque appel a
 * findAll/findByTitle re-resoudd l'Artist a partir de son nom (SELECT
 * dedie). Les tags sont charges dans une seconde requete.
 */
public class JdbcArtworkDao implements ArtworkDao {

    private static final String COLS = "a.id_artwork, a.title, a.creation_year, a.type, "
            + "a.medium, a.dimensions, a.description, a.price, a.status, ar.name AS artist_name";

    private static final String SQL_FIND_ALL =
            "SELECT " + COLS + " FROM artwork a "
                    + "JOIN artist ar ON ar.id_artist = a.id_artist "
                    + "ORDER BY a.title";

    private static final String SQL_FIND_BY_TITLE =
            "SELECT " + COLS + " FROM artwork a "
                    + "JOIN artist ar ON ar.id_artist = a.id_artist "
                    + "WHERE a.title = ?";

    private static final String SQL_FIND_BY_ARTIST =
            "SELECT " + COLS + " FROM artwork a "
                    + "JOIN artist ar ON ar.id_artist = a.id_artist "
                    + "WHERE ar.name = ? ORDER BY a.title";

    private static final String SQL_INSERT =
            "INSERT INTO artwork(title, creation_year, type, medium, dimensions, "
                    + "                   description, price, status, id_artist) "
                    + "VALUES(?, ?, ?, ?, ?, ?, ?, ?, "
                    + "       (SELECT id_artist FROM artist WHERE name = ?))";

    private static final String SQL_UPDATE =
            "UPDATE artwork SET creation_year = ?, type = ?, medium = ?, "
                    + "       dimensions = ?, description = ?, price = ?, status = ? "
                    + "WHERE title = ?";

    private static final String SQL_DELETE = "DELETE FROM artwork WHERE title = ?";

    private static final String SQL_TAGS_OF_ARTWORK =
            "SELECT t.name FROM artwork_tag t "
                    + "JOIN artwork_has_tag aht ON aht.id_tag = t.id_tag "
                    + "WHERE aht.id_artwork = ?";

    private static final String SQL_LINK_TAG =
            "INSERT INTO artwork_has_tag(id_artwork, id_tag) "
                    + "SELECT ?, id_tag FROM artwork_tag WHERE name = ?";

    private static final String SQL_UNLINK_ALL_TAGS =
            "DELETE FROM artwork_has_tag WHERE id_artwork = ?";

    @Override
    public List<Artwork> findAll() {
        List<Artwork> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Artwork a = mapRow(rs);
                loadTags(cn, rs.getInt("id_artwork"), a);
                list.add(a);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll Artwork : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Artwork> findByTitle(String title) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_TITLE)) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Artwork a = mapRow(rs);
                    loadTags(cn, rs.getInt("id_artwork"), a);
                    return Optional.of(a);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByTitle Artwork : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Artwork> findByArtistName(String artistName) {
        List<Artwork> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_ARTIST)) {
            ps.setString(1, artistName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Artwork a = mapRow(rs);
                    loadTags(cn, rs.getInt("id_artwork"), a);
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByArtistName : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public void save(Artwork artwork) {
        if (artwork.getArtist() == null || artwork.getArtist().getName() == null) {
            throw new IllegalArgumentException("Artwork sans artiste : INSERT impossible");
        }
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            int newId;
            try (PreparedStatement ps = cn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, artwork.getTitle());
                if (artwork.getCreationYear() != null) {
                    ps.setInt(2, artwork.getCreationYear());
                } else {
                    ps.setNull(2, java.sql.Types.INTEGER);
                }
                ps.setString(3, artwork.getType());
                ps.setString(4, artwork.getMedium());
                ps.setString(5, artwork.getDimensions());
                ps.setString(6, artwork.getDescription());
                ps.setDouble(7, artwork.getPrice());
                ps.setString(8, artwork.getStatus() != null ? artwork.getStatus().name() : "FOR_SALE");
                ps.setString(9, artwork.getArtist().getName());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Aucun id_artwork genere");
                    }
                    newId = keys.getInt(1);
                }
            }

            linkTags(cn, newId, artwork.getTags());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur save Artwork : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void update(Artwork artwork) {
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            try (PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)) {
                if (artwork.getCreationYear() != null) {
                    ps.setInt(1, artwork.getCreationYear());
                } else {
                    ps.setNull(1, java.sql.Types.INTEGER);
                }
                ps.setString(2, artwork.getType());
                ps.setString(3, artwork.getMedium());
                ps.setString(4, artwork.getDimensions());
                ps.setString(5, artwork.getDescription());
                ps.setDouble(6, artwork.getPrice());
                ps.setString(7, artwork.getStatus() != null ? artwork.getStatus().name() : "FOR_SALE");
                ps.setString(8, artwork.getTitle());
                ps.executeUpdate();
            }

            int id = idOf(cn, artwork.getTitle());
            try (PreparedStatement clear = cn.prepareStatement(SQL_UNLINK_ALL_TAGS)) {
                clear.setInt(1, id);
                clear.executeUpdate();
            }
            linkTags(cn, id, artwork.getTags());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur update Artwork : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void delete(String title) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_DELETE)) {
            ps.setString(1, title);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur delete Artwork : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------

    private Artwork mapRow(ResultSet rs) throws SQLException {
        Artwork a = new Artwork();
        a.setTitle(rs.getString("title"));
        int year = rs.getInt("creation_year");
        a.setCreationYear(rs.wasNull() ? null : year);
        a.setType(rs.getString("type"));
        a.setMedium(rs.getString("medium"));
        a.setDimensions(rs.getString("dimensions"));
        a.setDescription(rs.getString("description"));
        a.setPrice(rs.getDouble("price"));
        String status = rs.getString("status");
        if (status != null) {
            a.setStatus(Artwork.Status.valueOf(status));
        }
        Artist owner = new Artist();
        owner.setName(rs.getString("artist_name"));
        a.setArtist(owner);
        return a;
    }

    private void loadTags(Connection cn, int idArtwork, Artwork a) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_TAGS_OF_ARTWORK)) {
            ps.setInt(1, idArtwork);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    a.getTags().add(new ArtworkTag(rs.getString(1)));
                }
            }
        }
    }

    private void linkTags(Connection cn, int idArtwork, List<ArtworkTag> tags) throws SQLException {
        if (tags == null || tags.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = cn.prepareStatement(SQL_LINK_TAG)) {
            for (ArtworkTag t : tags) {
                ps.setInt(1, idArtwork);
                ps.setString(2, t.getName());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private int idOf(Connection cn, String title) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT id_artwork FROM artwork WHERE title = ?")) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Oeuvre introuvable : " + title);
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

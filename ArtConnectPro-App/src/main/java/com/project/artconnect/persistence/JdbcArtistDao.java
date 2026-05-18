package com.project.artconnect.persistence;

import com.project.artconnect.dao.ArtistDao;
import com.project.artconnect.model.Artist;
import com.project.artconnect.model.Discipline;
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
 * Implementation JDBC de {@link ArtistDao} adossee a la table
 * 'artist' (+ 'artist_discipline') de la base ArtConnect.
 *
 * Conventions importantes :
 * <ul>
 *   <li>tous les acces ouvrent leur propre Connection en
 *       try-with-resources et la referment automatiquement ;</li>
 *   <li>les requetes sont parametrees avec PreparedStatement ;</li>
 *   <li>les operations multi-tables (save / update) sont
 *       encapsulees dans une transaction explicite afin de garantir
 *       l'atomicite avec les liens vers 'discipline'.</li>
 * </ul>
 */
public class JdbcArtistDao implements ArtistDao {

    private static final String SQL_FIND_ALL =
            "SELECT id_artist, name, bio, birth_year, contact_email, phone, "
                    + "       city, website, social_media, is_active "
                    + "FROM artist ORDER BY name";

    private static final String SQL_FIND_BY_NAME =
            "SELECT id_artist, name, bio, birth_year, contact_email, phone, "
                    + "       city, website, social_media, is_active "
                    + "FROM artist WHERE name = ?";

    private static final String SQL_FIND_BY_CITY =
            "SELECT id_artist, name, bio, birth_year, contact_email, phone, "
                    + "       city, website, social_media, is_active "
                    + "FROM artist WHERE city = ? ORDER BY name";

    private static final String SQL_INSERT =
            "INSERT INTO artist(name, bio, birth_year, contact_email, phone, "
                    + "                  city, website, social_media, is_active) "
                    + "VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE artist SET bio = ?, birth_year = ?, contact_email = ?, "
                    + "       phone = ?, city = ?, website = ?, social_media = ?, "
                    + "       is_active = ? WHERE name = ?";

    private static final String SQL_DELETE = "DELETE FROM artist WHERE name = ?";

    private static final String SQL_DISCIPLINES_OF_ARTIST =
            "SELECT d.name FROM discipline d "
                    + "JOIN artist_discipline ad ON ad.id_discipline = d.id_discipline "
                    + "WHERE ad.id_artist = ?";

    private static final String SQL_LINK_DISCIPLINE =
            "INSERT INTO artist_discipline(id_artist, id_discipline) "
                    + "SELECT ?, id_discipline FROM discipline WHERE name = ?";

    private static final String SQL_UNLINK_ALL_DISCIPLINES =
            "DELETE FROM artist_discipline WHERE id_artist = ?";

    @Override
    public List<Artist> findAll() {
        List<Artist> artists = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Artist a = mapRow(rs);
                loadDisciplines(cn, rs.getInt("id_artist"), a);
                artists.add(a);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll Artist : " + e.getMessage(), e);
        }
        return artists;
    }

    @Override
    public Optional<Artist> findByName(String name) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_NAME)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Artist a = mapRow(rs);
                    loadDisciplines(cn, rs.getInt("id_artist"), a);
                    return Optional.of(a);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByName Artist : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Artist> findByCity(String city) {
        List<Artist> artists = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_CITY)) {
            ps.setString(1, city);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Artist a = mapRow(rs);
                    loadDisciplines(cn, rs.getInt("id_artist"), a);
                    artists.add(a);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByCity Artist : " + e.getMessage(), e);
        }
        return artists;
    }

    @Override
    public void save(Artist artist) {
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            int newId;
            try (PreparedStatement ps = cn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, artist.getName());
                ps.setString(2, artist.getBio());
                if (artist.getBirthYear() != null) {
                    ps.setInt(3, artist.getBirthYear());
                } else {
                    ps.setNull(3, java.sql.Types.INTEGER);
                }
                ps.setString(4, artist.getContactEmail());
                ps.setString(5, artist.getPhone());
                ps.setString(6, artist.getCity());
                ps.setString(7, artist.getWebsite());
                ps.setString(8, artist.getSocialMedia());
                ps.setBoolean(9, artist.isActive());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Aucun id_artist genere apres INSERT");
                    }
                    newId = keys.getInt(1);
                }
            }

            linkDisciplines(cn, newId, artist.getDisciplines());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur save Artist : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void update(Artist artist) {
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            try (PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)) {
                ps.setString(1, artist.getBio());
                if (artist.getBirthYear() != null) {
                    ps.setInt(2, artist.getBirthYear());
                } else {
                    ps.setNull(2, java.sql.Types.INTEGER);
                }
                ps.setString(3, artist.getContactEmail());
                ps.setString(4, artist.getPhone());
                ps.setString(5, artist.getCity());
                ps.setString(6, artist.getWebsite());
                ps.setString(7, artist.getSocialMedia());
                ps.setBoolean(8, artist.isActive());
                ps.setString(9, artist.getName());
                ps.executeUpdate();
            }

            int id = idOf(cn, artist.getName());
            try (PreparedStatement clear = cn.prepareStatement(SQL_UNLINK_ALL_DISCIPLINES)) {
                clear.setInt(1, id);
                clear.executeUpdate();
            }
            linkDisciplines(cn, id, artist.getDisciplines());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur update Artist : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void delete(String artistName) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_DELETE)) {
            ps.setString(1, artistName);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur delete Artist : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------
    // helpers prives
    // ------------------------------------------------------------------

    private Artist mapRow(ResultSet rs) throws SQLException {
        Artist a = new Artist();
        a.setName(rs.getString("name"));
        a.setBio(rs.getString("bio"));
        int by = rs.getInt("birth_year");
        a.setBirthYear(rs.wasNull() ? null : by);
        a.setContactEmail(rs.getString("contact_email"));
        a.setPhone(rs.getString("phone"));
        a.setCity(rs.getString("city"));
        a.setWebsite(rs.getString("website"));
        a.setSocialMedia(rs.getString("social_media"));
        a.setActive(rs.getBoolean("is_active"));
        return a;
    }

    private void loadDisciplines(Connection cn, int idArtist, Artist a) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_DISCIPLINES_OF_ARTIST)) {
            ps.setInt(1, idArtist);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    a.getDisciplines().add(new Discipline(rs.getString(1)));
                }
            }
        }
    }

    private void linkDisciplines(Connection cn, int idArtist, List<Discipline> disciplines) throws SQLException {
        if (disciplines == null || disciplines.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = cn.prepareStatement(SQL_LINK_DISCIPLINE)) {
            for (Discipline d : disciplines) {
                ps.setInt(1, idArtist);
                ps.setString(2, d.getName());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private int idOf(Connection cn, String name) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT id_artist FROM artist WHERE name = ?")) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Artiste introuvable : " + name);
                }
                return rs.getInt(1);
            }
        }
    }

    private void rollback(Connection cn) {
        if (cn != null) {
            try {
                cn.rollback();
            } catch (SQLException ignored) {
                // best effort
            }
        }
    }

    private void close(Connection cn) {
        if (cn != null) {
            try {
                cn.setAutoCommit(true);
                cn.close();
            } catch (SQLException ignored) {
                // best effort
            }
        }
    }
}

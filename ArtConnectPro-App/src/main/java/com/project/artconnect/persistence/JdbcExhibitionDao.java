package com.project.artconnect.persistence;

import com.project.artconnect.dao.ExhibitionDao;
import com.project.artconnect.model.Artwork;
import com.project.artconnect.model.Exhibition;
import com.project.artconnect.model.Gallery;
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
 * Implementation JDBC de {@link ExhibitionDao}.
 *
 * Les expositions referencent une galerie (FK id_gallery) et 0..n
 * oeuvres via la jonction 'exhibition_artwork'. Les triggers d'audit
 * trg_exhibition_audit_upd / trg_exhibition_audit_del de l'etape 3
 * tracent automatiquement toute modification ou suppression.
 */
public class JdbcExhibitionDao implements ExhibitionDao {

    private static final String COLS = "e.id_exhibition, e.title, e.start_date, e.end_date, "
            + "e.description, e.curator_name, e.theme, g.name AS gallery_name";

    private static final String SQL_FIND_ALL =
            "SELECT " + COLS + " FROM exhibition e "
                    + "JOIN gallery g ON g.id_gallery = e.id_gallery "
                    + "ORDER BY e.start_date DESC";

    private static final String SQL_FIND_BY_TITLE =
            "SELECT " + COLS + " FROM exhibition e "
                    + "JOIN gallery g ON g.id_gallery = e.id_gallery "
                    + "WHERE e.title = ?";

    private static final String SQL_FIND_BY_GALLERY =
            "SELECT " + COLS + " FROM exhibition e "
                    + "JOIN gallery g ON g.id_gallery = e.id_gallery "
                    + "WHERE g.name = ? ORDER BY e.start_date DESC";

    private static final String SQL_INSERT =
            "INSERT INTO exhibition(title, start_date, end_date, description, "
                    + "                       curator_name, theme, id_gallery) "
                    + "VALUES(?, ?, ?, ?, ?, ?, "
                    + "       (SELECT id_gallery FROM gallery WHERE name = ?))";

    private static final String SQL_UPDATE =
            "UPDATE exhibition SET start_date = ?, end_date = ?, description = ?, "
                    + "       curator_name = ?, theme = ? WHERE title = ?";

    private static final String SQL_DELETE = "DELETE FROM exhibition WHERE title = ?";

    private static final String SQL_ARTWORKS_OF_EXH =
            "SELECT a.title FROM artwork a "
                    + "JOIN exhibition_artwork ea ON ea.id_artwork = a.id_artwork "
                    + "WHERE ea.id_exhibition = ?";

    private static final String SQL_LINK_ARTWORK =
            "INSERT INTO exhibition_artwork(id_exhibition, id_artwork) "
                    + "SELECT ?, id_artwork FROM artwork WHERE title = ?";

    private static final String SQL_UNLINK_ALL_ARTWORKS =
            "DELETE FROM exhibition_artwork WHERE id_exhibition = ?";

    @Override
    public List<Exhibition> findAll() {
        List<Exhibition> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Exhibition e = mapRow(rs);
                loadArtworks(cn, rs.getInt("id_exhibition"), e);
                list.add(e);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll Exhibition : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Exhibition> findByTitle(String title) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_TITLE)) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Exhibition e = mapRow(rs);
                    loadArtworks(cn, rs.getInt("id_exhibition"), e);
                    return Optional.of(e);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByTitle Exhibition : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public List<Exhibition> findByGalleryName(String galleryName) {
        List<Exhibition> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_GALLERY)) {
            ps.setString(1, galleryName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Exhibition e = mapRow(rs);
                    loadArtworks(cn, rs.getInt("id_exhibition"), e);
                    list.add(e);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByGalleryName : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public void save(Exhibition exhibition) {
        if (exhibition.getGallery() == null || exhibition.getGallery().getName() == null) {
            throw new IllegalArgumentException("Exhibition sans galerie : INSERT impossible");
        }
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            int newId;
            try (PreparedStatement ps = cn.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, exhibition.getTitle());
                ps.setDate(2, exhibition.getStartDate() != null
                        ? Date.valueOf(exhibition.getStartDate()) : null);
                ps.setDate(3, exhibition.getEndDate() != null
                        ? Date.valueOf(exhibition.getEndDate()) : null);
                ps.setString(4, exhibition.getDescription());
                ps.setString(5, exhibition.getCuratorName());
                ps.setString(6, exhibition.getTheme());
                ps.setString(7, exhibition.getGallery().getName());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (!keys.next()) {
                        throw new SQLException("Aucun id_exhibition genere");
                    }
                    newId = keys.getInt(1);
                }
            }

            linkArtworks(cn, newId, exhibition.getArtworks());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur save Exhibition : " + e.getMessage(), e);
        } finally {
            close(cn);
        }
    }

    @Override
    public void update(Exhibition exhibition) {
        Connection cn = null;
        try {
            cn = ConnectionManager.getConnection();
            cn.setAutoCommit(false);

            try (PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)) {
                ps.setDate(1, exhibition.getStartDate() != null
                        ? Date.valueOf(exhibition.getStartDate()) : null);
                ps.setDate(2, exhibition.getEndDate() != null
                        ? Date.valueOf(exhibition.getEndDate()) : null);
                ps.setString(3, exhibition.getDescription());
                ps.setString(4, exhibition.getCuratorName());
                ps.setString(5, exhibition.getTheme());
                ps.setString(6, exhibition.getTitle());
                ps.executeUpdate();
            }

            int id = idOf(cn, exhibition.getTitle());
            try (PreparedStatement clear = cn.prepareStatement(SQL_UNLINK_ALL_ARTWORKS)) {
                clear.setInt(1, id);
                clear.executeUpdate();
            }
            linkArtworks(cn, id, exhibition.getArtworks());
            cn.commit();
        } catch (SQLException e) {
            rollback(cn);
            throw new RuntimeException("Erreur update Exhibition : " + e.getMessage(), e);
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
            throw new RuntimeException("Erreur delete Exhibition : " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------

    private Exhibition mapRow(ResultSet rs) throws SQLException {
        Exhibition e = new Exhibition();
        e.setTitle(rs.getString("title"));
        Date sd = rs.getDate("start_date");
        e.setStartDate(sd != null ? sd.toLocalDate() : null);
        Date ed = rs.getDate("end_date");
        e.setEndDate(ed != null ? ed.toLocalDate() : null);
        e.setDescription(rs.getString("description"));
        e.setCuratorName(rs.getString("curator_name"));
        e.setTheme(rs.getString("theme"));
        Gallery g = new Gallery();
        g.setName(rs.getString("gallery_name"));
        e.setGallery(g);
        return e;
    }

    private void loadArtworks(Connection cn, int idExh, Exhibition e) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(SQL_ARTWORKS_OF_EXH)) {
            ps.setInt(1, idExh);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Artwork a = new Artwork();
                    a.setTitle(rs.getString(1));
                    e.getArtworks().add(a);
                }
            }
        }
    }

    private void linkArtworks(Connection cn, int idExh, List<Artwork> artworks) throws SQLException {
        if (artworks == null || artworks.isEmpty()) {
            return;
        }
        try (PreparedStatement ps = cn.prepareStatement(SQL_LINK_ARTWORK)) {
            for (Artwork a : artworks) {
                ps.setInt(1, idExh);
                ps.setString(2, a.getTitle());
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    private int idOf(Connection cn, String title) throws SQLException {
        try (PreparedStatement ps = cn.prepareStatement(
                "SELECT id_exhibition FROM exhibition WHERE title = ?")) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("Exposition introuvable : " + title);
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

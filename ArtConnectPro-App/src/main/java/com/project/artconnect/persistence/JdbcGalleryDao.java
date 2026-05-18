package com.project.artconnect.persistence;

import com.project.artconnect.dao.GalleryDao;
import com.project.artconnect.model.Gallery;
import com.project.artconnect.util.ConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcGalleryDao implements GalleryDao {

    private static final String COLS = "id_gallery, name, address, owner_name, opening_hours, "
            + "contact_phone, rating, website";

    private static final String SQL_FIND_ALL =
            "SELECT " + COLS + " FROM gallery ORDER BY name";

    private static final String SQL_FIND_BY_NAME =
            "SELECT " + COLS + " FROM gallery WHERE name = ?";

    private static final String SQL_INSERT =
            "INSERT INTO gallery(name, address, owner_name, opening_hours, "
                    + "                    contact_phone, rating, website) "
                    + "VALUES(?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_UPDATE =
            "UPDATE gallery SET address = ?, owner_name = ?, opening_hours = ?, "
                    + "       contact_phone = ?, rating = ?, website = ? "
                    + "WHERE name = ?";

    private static final String SQL_DELETE = "DELETE FROM gallery WHERE name = ?";

    @Override
    public List<Gallery> findAll() {
        List<Gallery> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll Gallery : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Gallery> findByName(String name) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_NAME)) {
            ps.setString(1, name);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByName Gallery : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public void save(Gallery gallery) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_INSERT)) {
            ps.setString(1, gallery.getName());
            ps.setString(2, gallery.getAddress());
            ps.setString(3, gallery.getOwnerName());
            ps.setString(4, gallery.getOpeningHours());
            ps.setString(5, gallery.getContactPhone());
            ps.setDouble(6, gallery.getRating());
            ps.setString(7, gallery.getWebsite());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur save Gallery : " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Gallery gallery) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)) {
            ps.setString(1, gallery.getAddress());
            ps.setString(2, gallery.getOwnerName());
            ps.setString(3, gallery.getOpeningHours());
            ps.setString(4, gallery.getContactPhone());
            ps.setDouble(5, gallery.getRating());
            ps.setString(6, gallery.getWebsite());
            ps.setString(7, gallery.getName());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur update Gallery : " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String name) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_DELETE)) {
            ps.setString(1, name);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur delete Gallery : " + e.getMessage(), e);
        }
    }

    private Gallery mapRow(ResultSet rs) throws SQLException {
        Gallery g = new Gallery();
        g.setName(rs.getString("name"));
        g.setAddress(rs.getString("address"));
        g.setOwnerName(rs.getString("owner_name"));
        g.setOpeningHours(rs.getString("opening_hours"));
        g.setContactPhone(rs.getString("contact_phone"));
        g.setRating(rs.getDouble("rating"));
        g.setWebsite(rs.getString("website"));
        return g;
    }
}

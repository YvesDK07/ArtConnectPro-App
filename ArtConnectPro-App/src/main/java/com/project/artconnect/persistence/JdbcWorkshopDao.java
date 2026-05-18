package com.project.artconnect.persistence;

import com.project.artconnect.dao.WorkshopDao;
import com.project.artconnect.model.Artist;
import com.project.artconnect.model.Booking;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.model.Workshop;
import com.project.artconnect.util.ConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implementation JDBC de {@link WorkshopDao}.
 *
 * Schema cible (cf. artconnect_create.sql etape 2) :
 *   workshop(id_workshop, id_artist, title, date, duration_minutes,
 *            max_participants, price, location, description, level)
 *
 * Remarque : la colonne 'date' est un mot reserve MySQL ; on
 * l'entoure systematiquement de backticks dans les requetes et on
 * l'aliase en 'workshop_date' dans les SELECT pour clarifier le
 * mapping cote Java.
 *
 * La methode bookWorkshop delegue le controle de capacite au trigger
 * trg_workshop_capacity_check (etape 3) : si l'atelier est complet,
 * le serveur emet un SIGNAL SQLSTATE '45000' que JDBC remonte en
 * SQLException. Le DAO l'attrape et l'expose proprement a la couche
 * service.
 */
public class JdbcWorkshopDao implements WorkshopDao {

    private static final String COLS = "w.id_workshop, w.title, w.`date` AS workshop_date, "
            + "w.duration_minutes, w.max_participants, w.price, w.location, "
            + "w.description, w.level, ar.name AS instructor_name";

    private static final String SQL_FIND_ALL =
            "SELECT " + COLS + " FROM workshop w "
                    + "JOIN artist ar ON ar.id_artist = w.id_artist "
                    + "ORDER BY w.`date`";

    private static final String SQL_FIND_BY_TITLE =
            "SELECT " + COLS + " FROM workshop w "
                    + "JOIN artist ar ON ar.id_artist = w.id_artist "
                    + "WHERE w.title = ?";

    private static final String SQL_INSERT =
            "INSERT INTO workshop(title, `date`, duration_minutes, max_participants, "
                    + "                     price, location, description, level, id_artist) "
                    + "VALUES(?, ?, ?, ?, ?, ?, ?, ?, "
                    + "       (SELECT id_artist FROM artist WHERE name = ?))";

    private static final String SQL_UPDATE =
            "UPDATE workshop SET `date` = ?, duration_minutes = ?, max_participants = ?, "
                    + "       price = ?, location = ?, description = ?, level = ? "
                    + "WHERE title = ?";

    private static final String SQL_DELETE = "DELETE FROM workshop WHERE title = ?";

    private static final String SQL_BOOK =
            "INSERT INTO booking(id_member, id_workshop, booking_date, payment_status) "
                    + "SELECT m.id_member, w.id_workshop, NOW(), 'PENDING' "
                    + "FROM community_member m, workshop w "
                    + "WHERE m.email = ? AND w.title = ?";

    private static final String SQL_BOOKINGS_BY_MEMBER =
            "SELECT w.title AS workshop_title, w.`date` AS workshop_date, "
                    + "       w.duration_minutes, w.max_participants, w.price, "
                    + "       w.location, w.description, w.level, "
                    + "       ar.name AS instructor_name, "
                    + "       b.booking_date, b.payment_status, "
                    + "       m.name AS member_name, m.email AS member_email "
                    + "FROM booking b "
                    + "JOIN workshop w ON w.id_workshop = b.id_workshop "
                    + "JOIN artist ar ON ar.id_artist = w.id_artist "
                    + "JOIN community_member m ON m.id_member = b.id_member "
                    + "WHERE m.email = ? ORDER BY b.booking_date DESC";

    @Override
    public List<Workshop> findAll() {
        List<Workshop> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll Workshop : " + e.getMessage(), e);
        }
        return list;
    }

    @Override
    public Optional<Workshop> findByTitle(String title) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_BY_TITLE)) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findByTitle Workshop : " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    @Override
    public void save(Workshop workshop) {
        if (workshop.getInstructor() == null || workshop.getInstructor().getName() == null) {
            throw new IllegalArgumentException("Workshop sans instructeur : INSERT impossible");
        }
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_INSERT)) {
            ps.setString(1, workshop.getTitle());
            ps.setTimestamp(2, workshop.getDate() != null
                    ? Timestamp.valueOf(workshop.getDate()) : null);
            ps.setInt(3, workshop.getDurationMinutes());
            ps.setInt(4, workshop.getMaxParticipants());
            ps.setDouble(5, workshop.getPrice());
            ps.setString(6, workshop.getLocation());
            ps.setString(7, workshop.getDescription());
            ps.setString(8, workshop.getLevel() != null
                    ? workshop.getLevel().toLowerCase() : "beginner");
            ps.setString(9, workshop.getInstructor().getName());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur save Workshop : " + e.getMessage(), e);
        }
    }

    @Override
    public void update(Workshop workshop) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_UPDATE)) {
            ps.setTimestamp(1, workshop.getDate() != null
                    ? Timestamp.valueOf(workshop.getDate()) : null);
            ps.setInt(2, workshop.getDurationMinutes());
            ps.setInt(3, workshop.getMaxParticipants());
            ps.setDouble(4, workshop.getPrice());
            ps.setString(5, workshop.getLocation());
            ps.setString(6, workshop.getDescription());
            ps.setString(7, workshop.getLevel() != null
                    ? workshop.getLevel().toLowerCase() : "beginner");
            ps.setString(8, workshop.getTitle());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur update Workshop : " + e.getMessage(), e);
        }
    }

    @Override
    public void delete(String title) {
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_DELETE)) {
            ps.setString(1, title);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur delete Workshop : " + e.getMessage(), e);
        }
    }

    @Override
    public void bookWorkshop(Workshop workshop, CommunityMember member) {
        if (workshop == null || member == null) {
            throw new IllegalArgumentException("Workshop et member obligatoires");
        }
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_BOOK)) {
            ps.setString(1, member.getEmail());
            ps.setString(2, workshop.getTitle());
            int rows = ps.executeUpdate();
            if (rows == 0) {
                throw new RuntimeException(
                        "Reservation impossible : membre ou atelier introuvable.");
            }
        } catch (SQLException e) {
            // Le trigger trg_workshop_capacity_check leve un SIGNAL '45000'
            // quand l'atelier est plein ; la contrainte UNIQUE (id_member,
            // id_workshop) leve un ER_DUP_ENTRY.
            throw new RuntimeException(
                    "Reservation refusee : " + e.getMessage(), e);
        }
    }

    @Override
    public List<Booking> findBookingsByMemberEmail(String memberEmail) {
        List<Booking> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_BOOKINGS_BY_MEMBER)) {
            ps.setString(1, memberEmail);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Workshop w = new Workshop();
                    w.setTitle(rs.getString("workshop_title"));
                    Timestamp ts = rs.getTimestamp("workshop_date");
                    w.setDate(ts != null ? ts.toLocalDateTime() : null);
                    w.setDurationMinutes(rs.getInt("duration_minutes"));
                    w.setMaxParticipants(rs.getInt("max_participants"));
                    w.setPrice(rs.getDouble("price"));
                    w.setLocation(rs.getString("location"));
                    w.setDescription(rs.getString("description"));
                    w.setLevel(rs.getString("level"));
                    Artist instr = new Artist();
                    instr.setName(rs.getString("instructor_name"));
                    w.setInstructor(instr);

                    CommunityMember m = new CommunityMember();
                    m.setName(rs.getString("member_name"));
                    m.setEmail(rs.getString("member_email"));

                    Booking b = new Booking(w, m);
                    Timestamp bd = rs.getTimestamp("booking_date");
                    if (bd != null) {
                        b.setBookingDate(bd.toLocalDateTime());
                    }
                    b.setPaymentStatus(rs.getString("payment_status"));
                    list.add(b);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findBookingsByMemberEmail : " + e.getMessage(), e);
        }
        return list;
    }

    private Workshop mapRow(ResultSet rs) throws SQLException {
        Workshop w = new Workshop();
        w.setTitle(rs.getString("title"));
        Timestamp ts = rs.getTimestamp("workshop_date");
        w.setDate(ts != null ? ts.toLocalDateTime() : null);
        w.setDurationMinutes(rs.getInt("duration_minutes"));
        w.setMaxParticipants(rs.getInt("max_participants"));
        w.setPrice(rs.getDouble("price"));
        w.setLocation(rs.getString("location"));
        w.setDescription(rs.getString("description"));
        w.setLevel(rs.getString("level"));
        Artist instr = new Artist();
        instr.setName(rs.getString("instructor_name"));
        w.setInstructor(instr);
        return w;
    }
}

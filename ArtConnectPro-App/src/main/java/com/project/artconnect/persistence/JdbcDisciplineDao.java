package com.project.artconnect.persistence;

import com.project.artconnect.dao.DisciplineDao;
import com.project.artconnect.model.Discipline;
import com.project.artconnect.util.ConnectionManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class JdbcDisciplineDao implements DisciplineDao {

    private static final String SQL_FIND_ALL =
            "SELECT name FROM discipline ORDER BY name";

    @Override
    public List<Discipline> findAll() {
        List<Discipline> list = new ArrayList<>();
        try (Connection cn = ConnectionManager.getConnection();
             PreparedStatement ps = cn.prepareStatement(SQL_FIND_ALL);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new Discipline(rs.getString(1)));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur findAll Discipline : " + e.getMessage(), e);
        }
        return list;
    }
}

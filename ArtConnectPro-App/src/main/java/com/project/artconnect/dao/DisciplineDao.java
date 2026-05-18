package com.project.artconnect.dao;

import com.project.artconnect.model.Discipline;

import java.util.List;

/**
 * DAO en lecture pour la table de reference 'discipline'.
 */
public interface DisciplineDao {

    List<Discipline> findAll();
}

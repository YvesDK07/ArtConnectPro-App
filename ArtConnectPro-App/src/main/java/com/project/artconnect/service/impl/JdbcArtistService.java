package com.project.artconnect.service.impl;

import com.project.artconnect.dao.ArtistDao;
import com.project.artconnect.dao.DisciplineDao;
import com.project.artconnect.model.Artist;
import com.project.artconnect.model.Discipline;
import com.project.artconnect.persistence.JdbcArtistDao;
import com.project.artconnect.persistence.JdbcDisciplineDao;
import com.project.artconnect.service.ArtistService;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Implementation de {@link ArtistService} adossee aux DAO JDBC.
 *
 * Cette classe est l'unique implementation utilisee par l'UI quand
 * USE_JDBC = true dans {@link com.project.artconnect.util.ServiceProvider}.
 * Les regles metier simples (filtres, recherche) sont appliquees ici
 * afin que les DAO restent purement persistants.
 */
public class JdbcArtistService implements ArtistService {

    private final ArtistDao artistDao;
    private final DisciplineDao disciplineDao;

    public JdbcArtistService() {
        this(new JdbcArtistDao(), new JdbcDisciplineDao());
    }

    public JdbcArtistService(ArtistDao artistDao, DisciplineDao disciplineDao) {
        this.artistDao = artistDao;
        this.disciplineDao = disciplineDao;
    }

    @Override
    public List<Artist> getAllArtists() {
        return artistDao.findAll();
    }

    @Override
    public Optional<Artist> getArtistByName(String name) {
        return artistDao.findByName(name);
    }

    @Override
    public void createArtist(Artist artist) {
        artistDao.save(artist);
    }

    @Override
    public void updateArtist(Artist artist) {
        artistDao.update(artist);
    }

    @Override
    public void deleteArtist(String name) {
        artistDao.delete(name);
    }

    @Override
    public List<Discipline> getAllDisciplines() {
        return disciplineDao.findAll();
    }

    @Override
    public List<Artist> searchArtists(String query, String disciplineName, String city) {
        // Strategie : on filtre cote base quand on peut (city), puis on
        // raffine en memoire (texte libre + discipline). Cela evite de
        // construire une requete SQL dynamique trop lourde et reste
        // efficace tant que la table 'artist' ne depasse pas quelques
        // milliers de lignes.
        List<Artist> base;
        if (city != null && !city.isEmpty()) {
            base = artistDao.findByCity(city);
        } else {
            base = artistDao.findAll();
        }
        return base.stream()
                .filter(a -> query == null || query.isEmpty()
                        || a.getName().toLowerCase().contains(query.toLowerCase()))
                .filter(a -> disciplineName == null || disciplineName.isEmpty()
                        || a.getDisciplines().stream()
                                .anyMatch(d -> disciplineName.equals(d.getName())))
                .collect(Collectors.toList());
    }
}

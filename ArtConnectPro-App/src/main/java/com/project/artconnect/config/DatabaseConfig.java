package com.project.artconnect.config;

/**
 * Configuration de la connexion JDBC vers la base ArtConnect.
 *
 * Les valeurs peuvent etre surchargees au lancement par les variables
 * systeme :
 *   -Dartconnect.db.url=jdbc:mysql://localhost:3306/artconnect
 *   -Dartconnect.db.user=root
 *   -Dartconnect.db.password=motdepasse
 *
 * Si les variables ne sont pas fournies, les constantes ci-dessous sont
 * utilisees. ADAPTEZ-LES a votre environnement local.
 */
public final class DatabaseConfig {

    /** Hote, port et nom de schema de la base ArtConnect. */
    public static final String URL = System.getProperty(
            "artconnect.db.url",
            "jdbc:mysql://localhost:3306/artconnect?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");

    /** Utilisateur MySQL ayant les droits sur la base ArtConnect. */
    public static final String USER = System.getProperty(
            "artconnect.db.user",
            "artconnect_app");

    /** Mot de passe associe a USER. */
    public static final String PASSWORD = System.getProperty(
            "artconnect.db.password",
            "ArtConnect2026!");

    /** Driver JDBC charge au demarrage. */
    public static final String DRIVER = "com.mysql.cj.jdbc.Driver";

    private DatabaseConfig() {
        // classe utilitaire
    }
}

package com.project.artconnect.util;

import com.project.artconnect.config.DatabaseConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Fournit des connexions JDBC vers la base ArtConnect.
 *
 * Le driver est charge une seule fois (bloc statique). Chaque appel
 * a {@link #getConnection()} ouvre une nouvelle connexion : le code
 * appelant est responsable de la fermer (try-with-resources de
 * preference).
 */
public final class ConnectionManager {

    static {
        try {
            // Force le chargement du driver MySQL
            Class.forName(DatabaseConfig.DRIVER);
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                    "Driver JDBC introuvable : " + DatabaseConfig.DRIVER
                            + ". Verifiez la dependance mysql-connector-j dans le pom.xml.");
        }
    }

    private ConnectionManager() {
        // classe utilitaire
    }

    /**
     * Ouvre une connexion JDBC vers la base ArtConnect.
     *
     * @return une connexion ouverte, a fermer apres usage.
     * @throws SQLException en cas d'echec d'authentification ou d'URL invalide.
     */
    public static Connection getConnection() throws SQLException {
        Connection cn = DriverManager.getConnection(
                DatabaseConfig.URL,
                DatabaseConfig.USER,
                DatabaseConfig.PASSWORD);
        // Par defaut on travaille en autocommit ; les operations
        // multi-tables (ex. save d'un Artwork avec ses tags) le
        // desactivent ponctuellement et committent explicitement.
        cn.setAutoCommit(true);
        return cn;
    }

    /**
     * Verifie que la base est joignable. Utile pour un test au demarrage
     * de l'application.
     *
     * @return true si la connexion s'ouvre puis se ferme sans erreur.
     */
    public static boolean isReachable() {
        try (Connection cn = getConnection()) {
            return cn != null && !cn.isClosed();
        } catch (SQLException e) {
            System.err.println("[ConnectionManager] Base ArtConnect injoignable : " + e.getMessage());
            return false;
        }
    }
}

package com.project.artconnect;

import com.project.artconnect.ui.LoginWindow;
import com.project.artconnect.util.Session;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * Point d'entree de l'application ArtConnect Pro.
 *
 * Sequence de demarrage :
 *   1. Initialisation de ServiceProvider (declenche automatiquement
 *      la connexion JDBC ou la bascule InMemory).
 *   2. Affichage d'une fenetre modale LoginWindow ou l'utilisateur
 *      choisit son role : se connecter avec un email existant,
 *      creer un nouveau compte, ou continuer en visiteur.
 *   3. Affichage de la fenetre principale (MainView.fxml). Le
 *      controller principal lira Session.getRole() pour adapter
 *      l'UI au role choisi.
 */
public class MainApp extends Application {

    @Override
    public void start(Stage stage) throws Exception {
        // 1. Forcer l'initialisation precoce de ServiceProvider
        // (pour qu'on connaisse le mode des le login).
        com.project.artconnect.util.ServiceProvider.getArtistService();

        // 2. Login modal
        LoginWindow login = new LoginWindow();
        login.showAndWait();

        if (!login.hasLoggedIn()) {
            // L'utilisateur a ferme la fenetre sans choisir : on quitte.
            Platform.exit();
            return;
        }

        // 3. Fenetre principale
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/com/project/artconnect/ui/MainView.fxml"));
        Scene scene = new Scene(loader.load(), 1200, 800);

        stage.setTitle("ArtConnect Pro - " + Session.roleLabel()
                + " : " + Session.getName());
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

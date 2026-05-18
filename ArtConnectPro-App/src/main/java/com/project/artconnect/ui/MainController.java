package com.project.artconnect.ui;

import com.project.artconnect.util.ServiceProvider;
import com.project.artconnect.util.Session;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TabPane;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

/**
 * Controller principal de la fenetre.
 *
 * Responsabilites supplementaires par rapport au squelette :
 *
 *   1. Affiche dans la barre de statut le mode actif (JDBC ou
 *      InMemory) ainsi que le role et le nom de l'utilisateur
 *      connecte (issus de Session).
 *
 *   2. Ouvre automatiquement la fenetre RolePanel au demarrage
 *      pour les roles non-Visiteur, afin que les fonctionnalites
 *      autorisees soient immediatement accessibles.
 *
 *   3. Raccourci F2 : ouvre / replace au premier plan le panneau
 *      d'actions adapte au role.
 *
 *   4. Raccourci F5 : recharge la fenetre principale pour
 *      reafficher les tableaux a partir de la base. Permet de
 *      voir immediatement les insertions/suppressions faites
 *      depuis le RolePanel.
 *
 *   5. Methode statique requestRefresh() exposee a RolePanel
 *      pour declencher automatiquement le refresh apres chaque
 *      action utilisateur.
 */
public class MainController {

    /**
     * Reference vivante vers l'instance courante du controller.
     * Mise a jour par initialize(), utilisee par requestRefresh().
     */
    private static MainController instance;

    @FXML
    private TabPane mainTabPane;

    /** Libelle "ArtConnect Pro v1.0 | Mode: ..." en bas de fenetre. */
    @FXML
    private Label modeLabel;

    private RolePanel rolePanel;

    /**
     * Drapeau qui empeche la reouverture automatique du RolePanel
     * lors d'un refresh F5 (sinon il s'ouvrirait apres chaque
     * rafraichissement, ce qui est genant).
     */
    private static boolean suppressAutoOpenOnce = false;

    @FXML
    public void initialize() {
        instance = this;

        // 1. Statut : mode + role + nom
        if (modeLabel != null) {
            String mode = ServiceProvider.isJdbcMode() ? "JDBC (MySQL)" : "In-Memory";
            modeLabel.setText("ArtConnect Pro v1.0 | Mode: " + mode
                    + "  -  Connecte : " + Session.roleLabel()
                    + " (" + Session.getName() + ")"
                    + (Session.isVisitor()
                            ? "  -  Mode visiteur"
                            : "  -  F2 panneau / F5 rafraichir"));
        }

        // 2. Raccourcis clavier (EventFilter pour capturer la touche
        // meme si un autre composant a le focus)
        mainTabPane.sceneProperty().addListener((obs, oldScene, newScene) -> {
            if (newScene != null) {
                newScene.addEventFilter(KeyEvent.KEY_PRESSED, ev -> {
                    if (ev.getCode() == KeyCode.F2) {
                        openRolePanel();
                        ev.consume();
                    } else if (ev.getCode() == KeyCode.F5) {
                        refreshScene();
                        ev.consume();
                    }
                });

                // 3. Ouverture automatique du panneau pour les
                // roles actifs - sauf juste apres un refresh F5.
                if (!Session.isVisitor() && !suppressAutoOpenOnce) {
                    Platform.runLater(this::openRolePanel);
                }
                suppressAutoOpenOnce = false;
            }
        });
    }

    private void openRolePanel() {
        if (Session.isVisitor()) {
            return;
        }
        try {
            if (rolePanel == null || !rolePanel.isShowing()) {
                rolePanel = new RolePanel();
                rolePanel.show();
            } else {
                rolePanel.toFront();
                rolePanel.requestFocus();
            }
        } catch (RuntimeException ex) {
            ex.printStackTrace();
        }
    }

    /**
     * Recharge la fenetre principale en preservant l'onglet
     * selectionne. Appele par F5 et par requestRefresh().
     */
    private void refreshScene() {
        try {
            Scene scene = mainTabPane.getScene();
            if (scene == null) return;
            int selectedIndex = mainTabPane.getSelectionModel().getSelectedIndex();

            // Eviter la reouverture automatique du RolePanel
            // pendant ce refresh, le panneau utilisateur reste ouvert.
            suppressAutoOpenOnce = true;

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/com/project/artconnect/ui/MainView.fxml"));
            Parent root = loader.load();
            scene.setRoot(root);

            // Restaure l'onglet
            MainController newCtrl = loader.getController();
            if (newCtrl != null && newCtrl.mainTabPane != null && selectedIndex >= 0) {
                newCtrl.mainTabPane.getSelectionModel().select(selectedIndex);
            }
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * API publique appelee par RolePanel apres une action reussie.
     * Declenche un refresh asynchrone de la fenetre principale.
     */
    public static void requestRefresh() {
        if (instance != null) {
            Platform.runLater(instance::refreshScene);
        }
    }

    @FXML
    private void handleExit() {
        Platform.exit();
    }
}

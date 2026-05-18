package com.project.artconnect.ui;

import com.project.artconnect.model.Artist;
import com.project.artconnect.model.CommunityMember;
import com.project.artconnect.service.ArtistService;
import com.project.artconnect.service.CommunityService;
import com.project.artconnect.util.ServiceProvider;
import com.project.artconnect.util.Session;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Fenetre modale de connexion / inscription. S'affiche au
 * lancement de l'application, AVANT le chargement de la fenetre
 * principale (cf. MainApp).
 *
 * Trois flux possibles :
 *   1. Connexion par email : recherche dans artist.contact_email
 *      puis community_member.email. Reconnait aussi l'email
 *      admin special (Session.ADMIN_EMAIL).
 *   2. Creation d'un compte Membre ou Artiste : ouvre un
 *      formulaire dedie qui insere en base et connecte
 *      automatiquement l'utilisateur cree.
 *   3. Continuer en mode Visiteur (consultation seule).
 *
 * Pas de mot de passe : l'authentification reelle est
 * explicitement hors scope du projet (cf. rapport etape 1
 * section 2.1 et 2.2).
 */
public class LoginWindow extends Stage {

    private final ArtistService    artistService    = ServiceProvider.getArtistService();
    private final CommunityService communityService = ServiceProvider.getCommunityService();

    private boolean loggedIn = false;

    public LoginWindow() {
        setTitle("ArtConnect - Connexion");
        initModality(Modality.APPLICATION_MODAL);
        setResizable(false);
        setScene(new Scene(buildContent(), 460, 360));
    }

    public boolean hasLoggedIn() { return loggedIn; }

    private VBox buildContent() {
        Label title = new Label("Bienvenue sur ArtConnect");
        title.setFont(Font.font("Calibri", FontWeight.BOLD, 22));
        title.setStyle("-fx-text-fill: #1F4E79;");

        Label subtitle = new Label("Connectez-vous, creez un compte, ou continuez en visiteur.");
        subtitle.setStyle("-fx-text-fill: #555;");

        // Champ email
        Label emailLabel = new Label("Email :");
        TextField emailField = new TextField();
        emailField.setPromptText("votre.email@exemple.fr  (ou " + Session.ADMIN_EMAIL + " pour admin)");

        Button btnLogin = new Button("Se connecter");
        btnLogin.setDefaultButton(true);
        btnLogin.setMaxWidth(Double.MAX_VALUE);
        btnLogin.setOnAction(e -> tryLogin(emailField.getText()));

        Button btnCreate = new Button("Creer un compte");
        btnCreate.setMaxWidth(Double.MAX_VALUE);
        btnCreate.setOnAction(e -> openCreateAccountDialog());

        Button btnVisitor = new Button("Continuer en visiteur");
        btnVisitor.setMaxWidth(Double.MAX_VALUE);
        btnVisitor.setStyle("-fx-background-color: #E0E0E0;");
        btnVisitor.setOnAction(e -> {
            Session.loginAsVisitor();
            loggedIn = true;
            close();
        });

        // Aide pour la demo
        Label hint = new Label(
                "Astuce demo : utilisez 'jade.benoit@mail.fr' (Membre), "
              + "'eloise.marchetti@artmail.fr' (Artiste), ou '"
              + Session.ADMIN_EMAIL + "' (Admin).");
        hint.setWrapText(true);
        hint.setStyle("-fx-text-fill: #888; -fx-font-size: 11px;");

        VBox box = new VBox(12,
                title, subtitle,
                new Separator(),
                emailLabel, emailField, btnLogin,
                new Separator(),
                btnCreate, btnVisitor,
                hint);
        box.setPadding(new Insets(24));
        return box;
    }

    // --- Login ---

    private void tryLogin(String emailRaw) {
        if (emailRaw == null || emailRaw.isBlank()) {
            alert("Veuillez saisir un email.");
            return;
        }
        String emailLogin = emailRaw.trim().toLowerCase();

        // 1. Admin
        if (Session.ADMIN_EMAIL.equalsIgnoreCase(emailLogin)) {
            Session.loginAsAdmin();
            loggedIn = true;
            info("Connexion administrateur reussie.");
            close();
            return;
        }

        // 2. Artiste (par contact_email)
        for (Artist a : artistService.getAllArtists()) {
            if (a.getContactEmail() != null
                    && a.getContactEmail().equalsIgnoreCase(emailLogin)) {
                Session.loginAsArtist(a);
                loggedIn = true;
                info("Connecte en tant qu'artiste : " + a.getName());
                close();
                return;
            }
        }

        // 3. Membre
        for (CommunityMember m : communityService.getAllMembers()) {
            if (m.getEmail() != null
                    && m.getEmail().equalsIgnoreCase(emailLogin)) {
                Session.loginAsMember(m);
                loggedIn = true;
                info("Connecte en tant que membre : " + m.getName());
                close();
                return;
            }
        }

        // 4. Inconnu
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                "Aucun compte trouve pour cet email.\nVoulez-vous en creer un ?",
                ButtonType.YES, ButtonType.NO);
        a.setHeaderText(null);
        a.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) openCreateAccountDialog();
        });
    }

    // --- Creation de compte ---

    private void openCreateAccountDialog() {
        Dialog<String> typeChoice = new Dialog<>();
        typeChoice.setTitle("Creer un compte");
        typeChoice.setHeaderText("Quel type de compte souhaitez-vous creer ?");
        ButtonType bMember = new ButtonType("Membre",  ButtonBar.ButtonData.OK_DONE);
        ButtonType bArtist = new ButtonType("Artiste", ButtonBar.ButtonData.OK_DONE);
        ButtonType bCancel = new ButtonType("Annuler", ButtonBar.ButtonData.CANCEL_CLOSE);
        typeChoice.getDialogPane().getButtonTypes().setAll(bMember, bArtist, bCancel);
        typeChoice.setResultConverter(bt -> {
            if (bt == bMember) return "MEMBER";
            if (bt == bArtist) return "ARTIST";
            return null;
        });
        Optional<String> r = typeChoice.showAndWait();
        if (!r.isPresent()) return;
        if ("MEMBER".equals(r.get())) createMemberAccount();
        else                          createArtistAccount();
    }

    private void createMemberAccount() {
        Dialog<CommunityMember> dlg = new Dialog<>();
        dlg.setTitle("Nouveau compte Membre");

        TextField tfName  = new TextField();
        TextField tfEmail = new TextField();
        Spinner<Integer> spYear = new Spinner<>(1900, 2025, 2000);
        TextField tfPhone = new TextField();
        TextField tfCity  = new TextField();
        ComboBox<String> cbType = new ComboBox<>(
                FXCollections.observableArrayList("free", "premium"));
        cbType.getSelectionModel().select("free");

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Nom :"),       tfName);
        g.addRow(1, new Label("Email :"),     tfEmail);
        g.addRow(2, new Label("Annee :"),     spYear);
        g.addRow(3, new Label("Telephone :"), tfPhone);
        g.addRow(4, new Label("Ville :"),     tfCity);
        g.addRow(5, new Label("Type :"),      cbType);
        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfName.getText().isBlank() && !tfEmail.getText().isBlank()) {
                CommunityMember m = new CommunityMember();
                m.setName(tfName.getText());
                m.setEmail(tfEmail.getText().trim().toLowerCase());
                m.setBirthYear(spYear.getValue());
                m.setPhone(tfPhone.getText());
                m.setCity(tfCity.getText());
                m.setMembershipType(cbType.getValue());
                return m;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(m -> {
            try {
                communityService.createMember(m);
                Session.loginAsMember(m);
                loggedIn = true;
                info("Compte cree et connecte : " + m.getName());
                close();
            } catch (RuntimeException ex) {
                alert("Creation refusee :\n" + ex.getMessage());
            }
        });
    }

    private void createArtistAccount() {
        Dialog<Artist> dlg = new Dialog<>();
        dlg.setTitle("Nouveau compte Artiste");

        TextField tfName  = new TextField();
        TextField tfBio   = new TextField();
        Spinner<Integer> spYear = new Spinner<>(1800, 2020, 1990);
        TextField tfEmail = new TextField();
        TextField tfPhone = new TextField();
        TextField tfCity  = new TextField();
        TextField tfWeb   = new TextField();

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Nom :"),       tfName);
        g.addRow(1, new Label("Bio :"),       tfBio);
        g.addRow(2, new Label("Annee :"),     spYear);
        g.addRow(3, new Label("Email :"),     tfEmail);
        g.addRow(4, new Label("Telephone :"), tfPhone);
        g.addRow(5, new Label("Ville :"),     tfCity);
        g.addRow(6, new Label("Site web :"),  tfWeb);
        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfName.getText().isBlank() && !tfEmail.getText().isBlank()) {
                Artist a = new Artist();
                a.setName(tfName.getText());
                a.setBio(tfBio.getText());
                a.setBirthYear(spYear.getValue());
                a.setContactEmail(tfEmail.getText().trim().toLowerCase());
                a.setPhone(tfPhone.getText());
                a.setCity(tfCity.getText());
                a.setWebsite(tfWeb.getText());
                a.setActive(true);
                return a;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(a -> {
            try {
                artistService.createArtist(a);
                Session.loginAsArtist(a);
                loggedIn = true;
                info("Compte cree et connecte : " + a.getName());
                close();
            } catch (RuntimeException ex) {
                alert("Creation refusee :\n" + ex.getMessage());
            }
        });
    }

    // --- Helpers ---

    private void info(String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void alert(String msg) {
        Alert a = new Alert(Alert.AlertType.WARNING, msg, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }
}

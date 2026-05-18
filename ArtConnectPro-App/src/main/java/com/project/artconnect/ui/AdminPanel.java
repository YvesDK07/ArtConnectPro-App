package com.project.artconnect.ui;

import com.project.artconnect.model.*;
import com.project.artconnect.service.*;
import com.project.artconnect.util.ServiceProvider;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class AdminPanel extends Stage {

    // Services partages
    private final ArtistService     artistService     = ServiceProvider.getArtistService();
    private final ArtworkService    artworkService    = ServiceProvider.getArtworkService();
    private final GalleryService    galleryService    = ServiceProvider.getGalleryService();
    private final ExhibitionService exhibitionService = ServiceProvider.getExhibitionService();
    private final WorkshopService   workshopService   = ServiceProvider.getWorkshopService();
    private final CommunityService  communityService  = ServiceProvider.getCommunityService();

    // Identite "connectee" (combo en tete de fenetre)
    private final ComboBox<CommunityMember> currentMember = new ComboBox<>();
    private final ComboBox<Artist>          currentArtist = new ComboBox<>();

    public AdminPanel() {
        setTitle("Panneau d'administration ArtConnect");
        initModality(Modality.NONE);

        ScrollPane scroll = new ScrollPane(buildContent());
        scroll.setFitToWidth(true);
        setScene(new Scene(scroll, 720, 700));
    }

    private VBox buildContent() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(20));
        root.getChildren().addAll(
                buildHeader(),
                buildIdentitySection(),
                buildMemberSection(),
                buildArtistSection(),
                buildAdminSection()
        );
        return root;
    }

    private Label buildHeader() {
        Label l = new Label("Actions ArtConnect");
        l.setFont(Font.font("Calibri", FontWeight.BOLD, 22));
        l.setStyle("-fx-text-fill: #1F4E79;");
        return l;
    }

    // ------------------------------------------------------------------
    // Identite courante (membre + artiste connectes)
    // ------------------------------------------------------------------

    private TitledPane buildIdentitySection() {
        Label memberLabel = new Label("Membre connecte :");
        currentMember.setItems(FXCollections.observableArrayList(communityService.getAllMembers()));
        currentMember.setMaxWidth(Double.MAX_VALUE);
        currentMember.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(CommunityMember m) {
                return m == null ? "" : m.getName() + " (" + m.getEmail() + ")";
            }
            @Override public CommunityMember fromString(String s) { return null; }
        });
        if (!currentMember.getItems().isEmpty()) currentMember.getSelectionModel().selectFirst();

        Label artistLabel = new Label("Artiste connecte :");
        currentArtist.setItems(FXCollections.observableArrayList(artistService.getAllArtists()));
        currentArtist.setMaxWidth(Double.MAX_VALUE);
        currentArtist.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(Artist a) {
                return a == null ? "" : a.getName() + " (" + a.getCity() + ")";
            }
            @Override public Artist fromString(String s) { return null; }
        });
        if (!currentArtist.getItems().isEmpty()) currentArtist.getSelectionModel().selectFirst();

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.add(memberLabel, 0, 0); grid.add(currentMember, 1, 0);
        grid.add(artistLabel, 0, 1); grid.add(currentArtist, 1, 1);
        GridPane.setHgrow(currentMember, Priority.ALWAYS);
        GridPane.setHgrow(currentArtist, Priority.ALWAYS);

        TitledPane tp = new TitledPane("0. Identite simulee", grid);
        tp.setExpanded(true);
        return tp;
    }

    // ------------------------------------------------------------------
    // Actions Membre : reserver atelier, deposer avis
    // ------------------------------------------------------------------

    private TitledPane buildMemberSection() {
        Button btnBook   = new Button("Reserver un atelier");
        Button btnReview = new Button("Deposer un avis sur une oeuvre");
        btnBook.setOnAction(e -> onBookWorkshop());
        btnReview.setOnAction(e -> onAddReview());

        HBox box = new HBox(10, btnBook, btnReview);
        box.setPadding(new Insets(8));

        TitledPane tp = new TitledPane("1. Actions Membre (s'inscrire, deposer un avis)", box);
        tp.setExpanded(true);
        return tp;
    }

    private void onBookWorkshop() {
        CommunityMember m = currentMember.getValue();
        if (m == null) { alert("Selectionnez un membre dans la section 0."); return; }

        ChoiceDialog<Workshop> dlg = new ChoiceDialog<>(null, workshopService.getAllWorkshops());
        dlg.setTitle("Reserver un atelier");
        dlg.setHeaderText("Membre : " + m.getName());
        dlg.setContentText("Atelier :");
        Optional<Workshop> res = dlg.showAndWait();
        res.ifPresent(w -> {
            try {
                workshopService.bookWorkshop(w, m);
                info("Reservation enregistree pour " + m.getName() + " a " + w.getTitle() + ".");
            } catch (RuntimeException ex) {
                alert("Reservation refusee :\n" + ex.getMessage());
            }
        });
    }

    private void onAddReview() {
        CommunityMember m = currentMember.getValue();
        if (m == null) { alert("Selectionnez un membre dans la section 0."); return; }

        Dialog<Review> dlg = new Dialog<>();
        dlg.setTitle("Deposer un avis");
        dlg.setHeaderText("Avis de " + m.getName());

        ComboBox<Artwork> cbArtwork = new ComboBox<>(FXCollections.observableArrayList(artworkService.getAllArtworks()));
        Spinner<Integer> spRating   = new Spinner<>(1, 5, 5);
        TextArea taComment          = new TextArea();
        taComment.setPrefRowCount(3);

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Oeuvre :"),   cbArtwork);
        g.addRow(1, new Label("Note 1-5 :"), spRating);
        g.addRow(2, new Label("Commentaire :"), taComment);
        dlg.getDialogPane().setContent(g);

        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && cbArtwork.getValue() != null) {
                Review r = new Review();
                r.setReviewer(m);
                r.setArtwork(cbArtwork.getValue());
                r.setRating(spRating.getValue());
                r.setComment(taComment.getText());
                r.setReviewDate(LocalDate.now());
                return r;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(r -> {
            try {
                communityService.addReview(r);
                info("Avis enregistre.");
            } catch (RuntimeException ex) {
                alert("Avis refuse :\n" + ex.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // Actions Artiste : CRUD oeuvres, creer atelier
    // ------------------------------------------------------------------

    private TitledPane buildArtistSection() {
        Button btnAddArtwork    = new Button("Creer une oeuvre");
        Button btnDeleteArtwork = new Button("Supprimer une oeuvre");
        Button btnCreateWorkshop= new Button("Creer un atelier");

        btnAddArtwork.setOnAction(e -> onCreateArtwork());
        btnDeleteArtwork.setOnAction(e -> onDeleteArtwork());
        btnCreateWorkshop.setOnAction(e -> onCreateWorkshop());

        VBox box = new VBox(10,
                new HBox(10, btnAddArtwork, btnDeleteArtwork),
                new HBox(10, btnCreateWorkshop));
        box.setPadding(new Insets(8));

        TitledPane tp = new TitledPane("2. Actions Artiste (gerer mes oeuvres, animer un atelier)", box);
        tp.setExpanded(true);
        return tp;
    }

    private void onCreateArtwork() {
        Artist a = currentArtist.getValue();
        if (a == null) { alert("Selectionnez un artiste dans la section 0."); return; }

        Dialog<Artwork> dlg = new Dialog<>();
        dlg.setTitle("Creer une oeuvre");
        dlg.setHeaderText("Pour l'artiste : " + a.getName());

        TextField tfTitle = new TextField();
        Spinner<Integer> spYear = new Spinner<>(1800, 2030, LocalDate.now().getYear());
        TextField tfType   = new TextField();
        TextField tfMedium = new TextField();
        TextField tfPrice  = new TextField("0");
        ComboBox<Artwork.Status> cbStatus = new ComboBox<>(FXCollections.observableArrayList(Artwork.Status.values()));
        cbStatus.getSelectionModel().select(Artwork.Status.FOR_SALE);

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Titre :"),   tfTitle);
        g.addRow(1, new Label("Annee :"),   spYear);
        g.addRow(2, new Label("Type :"),    tfType);
        g.addRow(3, new Label("Medium :"),  tfMedium);
        g.addRow(4, new Label("Prix EUR :"),tfPrice);
        g.addRow(5, new Label("Statut :"),  cbStatus);
        dlg.getDialogPane().setContent(g);

        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfTitle.getText().isBlank()) {
                Artwork w = new Artwork();
                w.setTitle(tfTitle.getText());
                w.setCreationYear(spYear.getValue());
                w.setType(tfType.getText());
                w.setMedium(tfMedium.getText());
                try { w.setPrice(Double.parseDouble(tfPrice.getText().replace(',', '.'))); }
                catch (NumberFormatException ex) { w.setPrice(0); }
                w.setStatus(cbStatus.getValue());
                w.setArtist(a);
                return w;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(w -> {
            try {
                artworkService.createArtwork(w);
                info("Oeuvre creee : " + w.getTitle());
            } catch (RuntimeException ex) {
                alert("Creation refusee :\n" + ex.getMessage());
            }
        });
    }

    private void onDeleteArtwork() {
        Artist a = currentArtist.getValue();
        if (a == null) { alert("Selectionnez un artiste dans la section 0."); return; }
        List<Artwork> mine = artworkService.getArtworksByArtist(a);
        if (mine.isEmpty()) { alert("Cet artiste n'a pas d'oeuvre."); return; }

        ChoiceDialog<Artwork> dlg = new ChoiceDialog<>(null, mine);
        dlg.setTitle("Supprimer une oeuvre");
        dlg.setHeaderText("Artiste : " + a.getName());
        dlg.setContentText("Oeuvre a supprimer :");
        dlg.showAndWait().ifPresent(w -> {
            try {
                artworkService.deleteArtwork(w.getTitle());
                info("Oeuvre supprimee : " + w.getTitle());
            } catch (RuntimeException ex) {
                alert("Suppression refusee :\n" + ex.getMessage());
            }
        });
    }

    private void onCreateWorkshop() {
        Artist a = currentArtist.getValue();
        if (a == null) { alert("Selectionnez un artiste dans la section 0."); return; }

        Dialog<Workshop> dlg = new Dialog<>();
        dlg.setTitle("Creer un atelier");
        dlg.setHeaderText("Instructeur : " + a.getName());

        TextField tfTitle    = new TextField();
        DatePicker dpDate    = new DatePicker(LocalDate.now().plusMonths(1));
        Spinner<Integer> spDuration = new Spinner<>(30, 600, 120, 30);
        Spinner<Integer> spMax      = new Spinner<>(1, 50, 10);
        TextField tfPrice    = new TextField("0");
        TextField tfLocation = new TextField();
        ComboBox<String> cbLevel = new ComboBox<>(FXCollections.observableArrayList("beginner","intermediate","advanced"));
        cbLevel.getSelectionModel().select("beginner");

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Titre :"),           tfTitle);
        g.addRow(1, new Label("Date :"),            dpDate);
        g.addRow(2, new Label("Duree (min) :"),     spDuration);
        g.addRow(3, new Label("Places max :"),      spMax);
        g.addRow(4, new Label("Prix EUR :"),        tfPrice);
        g.addRow(5, new Label("Lieu :"),            tfLocation);
        g.addRow(6, new Label("Niveau :"),          cbLevel);
        dlg.getDialogPane().setContent(g);

        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfTitle.getText().isBlank()) {
                Workshop w = new Workshop();
                w.setTitle(tfTitle.getText());
                w.setDate(dpDate.getValue() == null ? null : dpDate.getValue().atTime(14, 0));
                w.setDurationMinutes(spDuration.getValue());
                w.setMaxParticipants(spMax.getValue());
                try { w.setPrice(Double.parseDouble(tfPrice.getText().replace(',', '.'))); }
                catch (NumberFormatException ex) { w.setPrice(0); }
                w.setLocation(tfLocation.getText());
                w.setLevel(cbLevel.getValue());
                w.setInstructor(a);
                return w;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(w -> {
            try {
                workshopService.createWorkshop(w);
                info("Atelier cree : " + w.getTitle());
            } catch (RuntimeException ex) {
                alert("Creation refusee :\n" + ex.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // Actions Administrateur : CRUD galeries, expos, artistes, membres
    // ------------------------------------------------------------------

    private TitledPane buildAdminSection() {
        Button btnNewGallery     = new Button("Creer une galerie");
        Button btnDelGallery     = new Button("Supprimer une galerie");
        Button btnNewExhibition  = new Button("Organiser une exposition");
        Button btnDelExhibition  = new Button("Supprimer une exposition");
        Button btnNewArtist      = new Button("Creer un artiste");
        Button btnDelArtist      = new Button("Supprimer un artiste");
        Button btnNewMember      = new Button("Creer un membre");
        Button btnDelMember      = new Button("Supprimer un membre");

        btnNewGallery.setOnAction(e -> onCreateGallery());
        btnDelGallery.setOnAction(e -> onDeleteGallery());
        btnNewExhibition.setOnAction(e -> onCreateExhibition());
        btnDelExhibition.setOnAction(e -> onDeleteExhibition());
        btnNewArtist.setOnAction(e -> onCreateArtist());
        btnDelArtist.setOnAction(e -> onDeleteArtist());
        btnNewMember.setOnAction(e -> onCreateMember());
        btnDelMember.setOnAction(e -> onDeleteMember());

        GridPane g = new GridPane();
        g.setHgap(10); g.setVgap(8); g.setPadding(new Insets(8));
        g.add(new Label("Galeries :"),   0, 0); g.add(btnNewGallery,    1, 0); g.add(btnDelGallery,    2, 0);
        g.add(new Label("Expositions :"),0, 1); g.add(btnNewExhibition, 1, 1); g.add(btnDelExhibition, 2, 1);
        g.add(new Label("Artistes :"),   0, 2); g.add(btnNewArtist,     1, 2); g.add(btnDelArtist,     2, 2);
        g.add(new Label("Membres :"),    0, 3); g.add(btnNewMember,     1, 3); g.add(btnDelMember,     2, 3);

        TitledPane tp = new TitledPane("3. Actions Administrateur (CRUD complet)", g);
        tp.setExpanded(true);
        return tp;
    }

    private void onCreateGallery() {
        Dialog<Gallery> dlg = new Dialog<>();
        dlg.setTitle("Creer une galerie");
        TextField tfName = new TextField(); TextField tfAddr = new TextField();
        TextField tfOwner= new TextField(); TextField tfHours= new TextField();
        TextField tfPhone= new TextField(); Spinner<Double> spRating = new Spinner<>(0, 5, 4.0, 0.1);
        TextField tfWeb  = new TextField();
        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Nom :"),        tfName);
        g.addRow(1, new Label("Adresse :"),    tfAddr);
        g.addRow(2, new Label("Proprietaire :"),tfOwner);
        g.addRow(3, new Label("Horaires :"),   tfHours);
        g.addRow(4, new Label("Telephone :"),  tfPhone);
        g.addRow(5, new Label("Note 0-5 :"),   spRating);
        g.addRow(6, new Label("Site web :"),   tfWeb);
        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfName.getText().isBlank()) {
                Gallery x = new Gallery();
                x.setName(tfName.getText()); x.setAddress(tfAddr.getText());
                x.setOwnerName(tfOwner.getText()); x.setOpeningHours(tfHours.getText());
                x.setContactPhone(tfPhone.getText()); x.setRating(spRating.getValue());
                x.setWebsite(tfWeb.getText());
                return x;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(x -> {
            try { galleryService.createGallery(x); info("Galerie creee : " + x.getName()); }
            catch (RuntimeException ex) { alert("Creation refusee :\n" + ex.getMessage()); }
        });
    }

    private void onDeleteGallery() {
        ChoiceDialog<Gallery> dlg = new ChoiceDialog<>(null, galleryService.getAllGalleries());
        dlg.setTitle("Supprimer une galerie");
        dlg.setContentText("Galerie :");
        dlg.showAndWait().ifPresent(x -> {
            try { galleryService.deleteGallery(x.getName()); info("Galerie supprimee."); }
            catch (RuntimeException ex) { alert("Suppression refusee :\n" + ex.getMessage()); }
        });
    }

    private void onCreateExhibition() {
        Dialog<Exhibition> dlg = new Dialog<>();
        dlg.setTitle("Organiser une exposition");
        TextField tfTitle  = new TextField();
        DatePicker dpStart = new DatePicker(LocalDate.now());
        DatePicker dpEnd   = new DatePicker(LocalDate.now().plusMonths(2));
        TextField tfTheme  = new TextField();
        TextField tfCurator= new TextField();
        ComboBox<Gallery> cbGallery = new ComboBox<>(FXCollections.observableArrayList(galleryService.getAllGalleries()));
        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Titre :"),     tfTitle);
        g.addRow(1, new Label("Date debut :"),dpStart);
        g.addRow(2, new Label("Date fin :"),  dpEnd);
        g.addRow(3, new Label("Theme :"),     tfTheme);
        g.addRow(4, new Label("Curateur :"),  tfCurator);
        g.addRow(5, new Label("Galerie :"),   cbGallery);

        // Etiquette d'erreur (visible uniquement si end_date < start_date).
        Label lblDateErr = new Label("La date de fin doit etre posterieure ou egale a la date de debut.");
        lblDateErr.setStyle("-fx-text-fill: #B22222; -fx-font-size: 11px;");
        lblDateErr.setVisible(false);
        g.add(lblDateErr, 1, 6);

        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        // Validation client : end_date >= start_date.
        // Le CHECK chk_exhibition_dates en BD reste le filet de securite ;
        // ce listener evite simplement un aller-retour serveur pour un cas
        // evident et donne un retour immediat a l'utilisateur (cf. rapport
        // etape 5 partie 1, section 5.1).
        Button btnOk = (Button) dlg.getDialogPane().lookupButton(ButtonType.OK);
        Runnable validateDates = () -> {
            LocalDate s = dpStart.getValue();
            LocalDate ed = dpEnd.getValue();
            boolean bad = (s != null && ed != null && ed.isBefore(s));
            lblDateErr.setVisible(bad);
            if (btnOk != null) btnOk.setDisable(bad);
        };
        dpStart.valueProperty().addListener((obs, ov, nv) -> validateDates.run());
        dpEnd.valueProperty().addListener((obs, ov, nv) -> validateDates.run());

        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfTitle.getText().isBlank() && cbGallery.getValue() != null) {
                Exhibition e = new Exhibition();
                e.setTitle(tfTitle.getText()); e.setStartDate(dpStart.getValue());
                e.setEndDate(dpEnd.getValue()); e.setTheme(tfTheme.getText());
                e.setCuratorName(tfCurator.getText()); e.setGallery(cbGallery.getValue());
                return e;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(x -> {
            try { exhibitionService.createExhibition(x); info("Exposition creee : " + x.getTitle()); }
            catch (RuntimeException ex) { alert("Creation refusee :\n" + ex.getMessage()); }
        });
    }

    private void onDeleteExhibition() {
        ChoiceDialog<Exhibition> dlg = new ChoiceDialog<>(null, exhibitionService.getAllExhibitions());
        dlg.setTitle("Supprimer une exposition");
        dlg.setContentText("Exposition :");
        dlg.showAndWait().ifPresent(x -> {
            try { exhibitionService.deleteExhibition(x.getTitle()); info("Exposition supprimee."); }
            catch (RuntimeException ex) { alert("Suppression refusee :\n" + ex.getMessage()); }
        });
    }

    private void onCreateArtist() {
        Dialog<Artist> dlg = new Dialog<>();
        dlg.setTitle("Creer un artiste");
        TextField tfName  = new TextField(); TextField tfBio  = new TextField();
        Spinner<Integer> spYear = new Spinner<>(1800, 2020, 1990);
        TextField tfEmail = new TextField(); TextField tfPhone = new TextField();
        TextField tfCity  = new TextField(); TextField tfWeb   = new TextField();
        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Nom :"),      tfName);
        g.addRow(1, new Label("Bio :"),      tfBio);
        g.addRow(2, new Label("Annee :"),    spYear);
        g.addRow(3, new Label("Email :"),    tfEmail);
        g.addRow(4, new Label("Telephone :"),tfPhone);
        g.addRow(5, new Label("Ville :"),    tfCity);
        g.addRow(6, new Label("Site web :"), tfWeb);
        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfName.getText().isBlank()) {
                Artist a = new Artist();
                a.setName(tfName.getText()); a.setBio(tfBio.getText());
                a.setBirthYear(spYear.getValue()); a.setContactEmail(tfEmail.getText());
                a.setPhone(tfPhone.getText());     a.setCity(tfCity.getText());
                a.setWebsite(tfWeb.getText());     a.setActive(true);
                return a;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(a -> {
            try { artistService.createArtist(a); info("Artiste cree : " + a.getName()); }
            catch (RuntimeException ex) { alert("Creation refusee :\n" + ex.getMessage()); }
        });
    }

    private void onDeleteArtist() {
        ChoiceDialog<Artist> dlg = new ChoiceDialog<>(null, artistService.getAllArtists());
        dlg.setTitle("Supprimer un artiste");
        dlg.setContentText("Artiste :");
        dlg.showAndWait().ifPresent(a -> {
            try { artistService.deleteArtist(a.getName()); info("Artiste supprime."); }
            catch (RuntimeException ex) { alert("Suppression refusee :\n" + ex.getMessage()); }
        });
    }

    private void onCreateMember() {
        Dialog<CommunityMember> dlg = new Dialog<>();
        dlg.setTitle("Creer un membre");
        TextField tfName  = new TextField(); TextField tfEmail = new TextField();
        Spinner<Integer> spYear = new Spinner<>(1900, 2025, 2000);
        TextField tfPhone = new TextField(); TextField tfCity  = new TextField();
        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList("free","premium"));
        cbType.getSelectionModel().select("free");

        GridPane g = new GridPane(); g.setHgap(10); g.setVgap(10); g.setPadding(new Insets(15));
        g.addRow(0, new Label("Nom :"),      tfName);
        g.addRow(1, new Label("Email :"),    tfEmail);
        g.addRow(2, new Label("Annee :"),    spYear);
        g.addRow(3, new Label("Telephone :"),tfPhone);
        g.addRow(4, new Label("Ville :"),    tfCity);
        g.addRow(5, new Label("Type :"),     cbType);
        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt == ButtonType.OK && !tfName.getText().isBlank()) {
                CommunityMember m = new CommunityMember();
                m.setName(tfName.getText()); m.setEmail(tfEmail.getText());
                m.setBirthYear(spYear.getValue()); m.setPhone(tfPhone.getText());
                m.setCity(tfCity.getText());       m.setMembershipType(cbType.getValue());
                return m;
            }
            return null;
        });
        dlg.showAndWait().ifPresent(m -> {
            try { communityService.createMember(m); info("Membre cree : " + m.getName()); }
            catch (RuntimeException ex) { alert("Creation refusee :\n" + ex.getMessage()); }
        });
    }

    private void onDeleteMember() {
        ChoiceDialog<CommunityMember> dlg = new ChoiceDialog<>(null, communityService.getAllMembers());
        dlg.setTitle("Supprimer un membre");
        dlg.setContentText("Membre :");
        dlg.showAndWait().ifPresent(m -> {
            try { communityService.deleteMember(m.getEmail()); info("Membre supprime."); }
            catch (RuntimeException ex) { alert("Suppression refusee :\n" + ex.getMessage()); }
        });
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void info(String message) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void alert(String message) {
        Alert a = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        a.setHeaderText(null);
        a.showAndWait();
    }
}
package com.project.artconnect.util;

import com.project.artconnect.service.*;
import com.project.artconnect.service.impl.*;

/**
 * Fabrique unique pour la couche service.
 *
 * Mode de fonctionnement decide une fois au demarrage par la
 * propriete systeme -Dartconnect.mode (jdbc, memory, auto).
 * Defaut : auto, qui essaie JDBC et bascule sur InMemory si la
 * base ArtConnect n'est pas joignable.
 */
public class ServiceProvider {

    private static final ArtistService     artistService;
    private static final ArtworkService    artworkService;
    private static final GalleryService    galleryService;
    private static final ExhibitionService exhibitionService;
    private static final WorkshopService   workshopService;
    private static final CommunityService  communityService;
    private static final boolean jdbcMode;

    static {
        String mode = System.getProperty("artconnect.mode", "auto").toLowerCase();
        boolean wantJdbc;

        switch (mode) {
            case "memory":
                wantJdbc = false;
                break;
            case "jdbc":
                wantJdbc = true;
                break;
            default: // "auto"
                if (ConnectionManager.isReachable()) {
                    wantJdbc = true;
                    System.out.println(
                            "[ServiceProvider] Mode AUTO : base ArtConnect joignable -> JDBC actif.");
                } else {
                    wantJdbc = false;
                    System.err.println(
                            "[ServiceProvider] Mode AUTO : base ArtConnect INJOIGNABLE.");
                    System.err.println(
                            "[ServiceProvider] Bascule automatique en mode InMemory.");
                    System.err.println(
                            "[ServiceProvider] Pour utiliser la base reelle, verifiez "
                                    + "DatabaseConfig puis relancez avec -Dartconnect.mode=jdbc.");
                }
                break;
        }

        if (wantJdbc) {
            artistService     = new JdbcArtistService();
            artworkService    = new JdbcArtworkService();
            galleryService    = new JdbcGalleryService();
            exhibitionService = new JdbcExhibitionService();
            workshopService   = new JdbcWorkshopService();
            communityService  = new JdbcCommunityService();
            jdbcMode = true;
            System.out.println("[ServiceProvider] Couche service : JDBC (MySQL).");
        } else {
            InMemoryArtistService    a  = new InMemoryArtistService();
            InMemoryArtworkService   aw = new InMemoryArtworkService();
            aw.initData(a);
            InMemoryGalleryService   g  = new InMemoryGalleryService();
            g.initData(aw);
            InMemoryWorkshopService  w  = new InMemoryWorkshopService();
            w.initData(a);
            InMemoryCommunityService c  = new InMemoryCommunityService();
            c.initData(aw);
            artistService     = a;
            artworkService    = aw;
            galleryService    = g;
            exhibitionService = new InMemoryExhibitionService(g);
            workshopService   = w;
            communityService  = c;
            jdbcMode = false;
            System.out.println("[ServiceProvider] Couche service : InMemory (donnees fictives).");
        }
    }

    private ServiceProvider() { }

    public static ArtistService     getArtistService()     { return artistService; }
    public static ArtworkService    getArtworkService()    { return artworkService; }
    public static GalleryService    getGalleryService()    { return galleryService; }
    public static ExhibitionService getExhibitionService() { return exhibitionService; }
    public static WorkshopService   getWorkshopService()   { return workshopService; }
    public static CommunityService  getCommunityService()  { return communityService; }
    public static boolean           isJdbcMode()           { return jdbcMode; }
}

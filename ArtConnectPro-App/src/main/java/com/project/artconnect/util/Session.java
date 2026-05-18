package com.project.artconnect.util;

import com.project.artconnect.model.Artist;
import com.project.artconnect.model.CommunityMember;

/**
 * Session utilisateur courante (statique, partagee dans toute
 * l'application apres la phase de login).
 *
 * Le scope de l'etape 1 indiquait : "Authentification / gestion
 * des roles utilisateurs - Non" pour l'application en l'etat. La
 * connexion implementee ici est volontairement simplifiee (par
 * email seul, sans mot de passe) ; elle sert uniquement de
 * simulation pour permettre la demonstration des fonctionnalites
 * par role lors de la soutenance.
 */
public class Session {

    public enum Role { VISITOR, MEMBER, ARTIST, ADMIN }

    /** Email special reconnu comme administrateur. */
    public static final String ADMIN_EMAIL = "admin@artconnect.fr";

    private static Role            role     = Role.VISITOR;
    private static String          email    = null;
    private static String          name     = "Visiteur anonyme";
    private static CommunityMember member   = null;
    private static Artist          artist   = null;

    private Session() {}

    // --- Connexions ---

    public static void loginAsAdmin() {
        role  = Role.ADMIN;
        email = ADMIN_EMAIL;
        name  = "Administrateur";
        member = null;
        artist = null;
    }

    public static void loginAsMember(CommunityMember m) {
        role   = Role.MEMBER;
        email  = m.getEmail();
        name   = m.getName();
        member = m;
        artist = null;
    }

    public static void loginAsArtist(Artist a) {
        role   = Role.ARTIST;
        email  = a.getContactEmail();
        name   = a.getName();
        member = null;
        artist = a;
    }

    public static void loginAsVisitor() {
        role   = Role.VISITOR;
        email  = null;
        name   = "Visiteur anonyme";
        member = null;
        artist = null;
    }

    public static void logout() {
        loginAsVisitor();
    }

    // --- Accesseurs ---

    public static Role            getRole()   { return role; }
    public static String          getEmail()  { return email; }
    public static String          getName()   { return name; }
    public static CommunityMember getMember() { return member; }
    public static Artist          getArtist() { return artist; }

    public static boolean isAdmin()   { return role == Role.ADMIN; }
    public static boolean isArtist()  { return role == Role.ARTIST; }
    public static boolean isMember()  { return role == Role.MEMBER; }
    public static boolean isVisitor() { return role == Role.VISITOR; }

    public static String roleLabel() {
        switch (role) {
            case ADMIN:  return "Administrateur";
            case ARTIST: return "Artiste";
            case MEMBER: return "Membre";
            default:     return "Visiteur";
        }
    }
}

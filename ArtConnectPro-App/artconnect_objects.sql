USE artconnect;


-- =====================================================================
-- A. TABLE D'AUDIT (necessaire pour les triggers d'audit)
-- =====================================================================
-- Table technique qui stocke l'historique des operations sensibles
-- (modifications/suppressions d'expositions, ventes d'oeuvres).

DROP TABLE IF EXISTS audit_log;
CREATE TABLE audit_log (
    id_log         INT AUTO_INCREMENT PRIMARY KEY,
    log_date       DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    table_name     VARCHAR(50) NOT NULL,
    action_type    VARCHAR(20) NOT NULL,
    record_id      INT,
    db_user        VARCHAR(100) NOT NULL,
    details        VARCHAR(500)
) ENGINE=InnoDB;


-- =====================================================================
-- B. INDEX (4 index) - cf. CM2 p.28
-- =====================================================================
-- MySQL InnoDB cree deja automatiquement un index sur :
--   * chaque cle primaire,
--   * chaque colonne UNIQUE,
--   * chaque cle etrangere (cote referencant).
-- Les index ci-dessous ciblent des colonnes utilisees dans les filtres
-- WHERE et tris ORDER BY de l'application ArtConnect.

-- B.1 Index sur artwork.status
-- Justification : la page "Discover" filtre frequemment par statut.
CREATE INDEX idx_artwork_status ON artwork (status);

-- B.2 Index sur workshop.date
-- Justification : la page "Workshops" liste les ateliers a venir.
CREATE INDEX idx_workshop_date ON workshop (date);

-- B.3 Index composite sur exhibition (start_date, end_date)
-- Justification : la requete "expositions actives a une date D" pose
--   WHERE start_date <= D AND end_date >= D.
CREATE INDEX idx_exhibition_dates ON exhibition (start_date, end_date);

-- B.4 Index sur community_member.city
-- Justification : la fonctionnalite "membres par ville" filtre sur city.
CREATE INDEX idx_member_city ON community_member (city);


-- =====================================================================
-- C. VUES (4 vues) - cf. CM2 p.10-13
-- =====================================================================

-- C.1 v_active_artists
-- Securite : masque telephone et email aux utilisateurs non admin
CREATE OR REPLACE VIEW v_active_artists AS
SELECT a.id_artist,
       a.name,
       a.bio,
       a.birth_year,
       a.city,
       a.website,
       a.social_media
  FROM artist a
  WHERE a.is_active = TRUE;

-- C.2 v_artwork_catalog
-- Simplification : joint artwork + artist + note moyenne (3 tables)
CREATE OR REPLACE VIEW v_artwork_catalog AS
SELECT a.id_artwork,
       a.title,
       a.creation_year,
       a.type,
       a.medium,
       a.price,
       a.status,
       ar.name                                 AS artist_name,
       ar.city                                 AS artist_city,
       COALESCE(AVG(r.rating), 0)              AS avg_rating,
       COUNT(r.id_review)                      AS nb_reviews
  FROM artwork a
  JOIN artist ar ON ar.id_artist = a.id_artist
  LEFT JOIN review r ON r.id_artwork = a.id_artwork
  GROUP BY a.id_artwork, ar.id_artist;

-- C.3 v_upcoming_workshops
-- Donnees derivees : ateliers a venir + places disponibles
CREATE OR REPLACE VIEW v_upcoming_workshops AS
SELECT w.id_workshop,
       w.title,
       w.date,
       w.duration_minutes,
       w.max_participants,
       w.price,
       w.location,
       w.level,
       ar.name                                          AS instructor_name,
       (w.max_participants -
        (SELECT COUNT(*) FROM booking b WHERE b.id_workshop = w.id_workshop))
                                                        AS seats_available
  FROM workshop w
  JOIN artist ar ON ar.id_artist = w.id_artist
  WHERE w.date >= NOW();

-- C.4 v_member_public
-- Securite RGPD : ne devoile que nom, ville, type de membre
CREATE OR REPLACE VIEW v_member_public AS
SELECT m.id_member,
       m.name,
       m.city,
       m.membership_type
  FROM community_member m;


-- =====================================================================
-- D. TRIGGERS (7 triggers) - cf. CM4 p.23-25
-- =====================================================================

DELIMITER $$

-- D.1 trg_workshop_capacity_check
-- Interdit l'inscription si l'atelier est complet (cf. CM4 p.24
-- "garantir que les modifications respectent certaines regles metier")
DROP TRIGGER IF EXISTS trg_workshop_capacity_check $$
CREATE TRIGGER trg_workshop_capacity_check
BEFORE INSERT ON booking
FOR EACH ROW
BEGIN
    DECLARE v_current INT;
    DECLARE v_max     INT;

    SELECT COUNT(*) INTO v_current
      FROM booking
      WHERE id_workshop = NEW.id_workshop;

    SELECT max_participants INTO v_max
      FROM workshop
      WHERE id_workshop = NEW.id_workshop;

    IF v_current >= v_max THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Atelier complet : capacite max atteinte.';
    END IF;
END $$


-- D.2 trg_workshop_no_past_date (2 triggers, INSERT + UPDATE)
-- Interdit la creation/modification d'un atelier vers une date passee.
DROP TRIGGER IF EXISTS trg_workshop_no_past_date_ins $$
CREATE TRIGGER trg_workshop_no_past_date_ins
BEFORE INSERT ON workshop
FOR EACH ROW
BEGIN
    IF NEW.date < NOW() THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'La date de l atelier ne peut pas etre dans le passe.';
    END IF;
END $$

DROP TRIGGER IF EXISTS trg_workshop_no_past_date_upd $$
CREATE TRIGGER trg_workshop_no_past_date_upd
BEFORE UPDATE ON workshop
FOR EACH ROW
BEGIN
    IF NEW.date <> OLD.date AND NEW.date < NOW() THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'La nouvelle date de l atelier ne peut pas etre dans le passe.';
    END IF;
END $$


-- D.3 trg_exhibition_audit (2 triggers, AFTER UPDATE + AFTER DELETE)
-- Enregistre les modifications pour l'audit (cf. CM4 p.24)
DROP TRIGGER IF EXISTS trg_exhibition_audit_upd $$
CREATE TRIGGER trg_exhibition_audit_upd
AFTER UPDATE ON exhibition
FOR EACH ROW
BEGIN
    INSERT INTO audit_log (table_name, action_type, record_id, db_user, details)
    VALUES (
        'exhibition',
        'UPDATE',
        NEW.id_exhibition,
        CURRENT_USER(),
        CONCAT('title=', NEW.title, ' end_date: ', IFNULL(OLD.end_date,'NULL'),
               ' -> ', IFNULL(NEW.end_date,'NULL'))
    );
END $$

DROP TRIGGER IF EXISTS trg_exhibition_audit_del $$
CREATE TRIGGER trg_exhibition_audit_del
AFTER DELETE ON exhibition
FOR EACH ROW
BEGIN
    INSERT INTO audit_log (table_name, action_type, record_id, db_user, details)
    VALUES (
        'exhibition',
        'DELETE',
        OLD.id_exhibition,
        CURRENT_USER(),
        CONCAT('title=', OLD.title, ' supprimee.')
    );
END $$


-- D.4 trg_artwork_status_on_sale
-- Met automatiquement a jour les autres oeuvres au statut SOLD :
-- quand une oeuvre passe a SOLD, on log l'evenement.
DROP TRIGGER IF EXISTS trg_artwork_status_on_sale $$
CREATE TRIGGER trg_artwork_status_on_sale
AFTER UPDATE ON artwork
FOR EACH ROW
BEGIN
    IF OLD.status <> 'SOLD' AND NEW.status = 'SOLD' THEN
        INSERT INTO audit_log (table_name, action_type, record_id, db_user, details)
        VALUES (
            'artwork',
            'SALE',
            NEW.id_artwork,
            CURRENT_USER(),
            CONCAT('Vente de l oeuvre : ', NEW.title, ' au prix de ', NEW.price, ' EUR.')
        );
    END IF;
END $$


-- D.5 trg_review_no_self_artwork
-- Interdit a un artiste de noter ses propres oeuvres.
-- Heuristique : on rapproche par email (artist.contact_email = member.email)
DROP TRIGGER IF EXISTS trg_review_no_self_artwork $$
CREATE TRIGGER trg_review_no_self_artwork
BEFORE INSERT ON review
FOR EACH ROW
BEGIN
    DECLARE v_count INT;

    SELECT COUNT(*) INTO v_count
      FROM artwork a
      JOIN artist  ar ON ar.id_artist = a.id_artist
      JOIN community_member m ON m.email = ar.contact_email
      WHERE a.id_artwork = NEW.id_artwork
        AND m.id_member  = NEW.id_member;

    IF v_count > 0 THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Un artiste ne peut pas noter ses propres oeuvres.';
    END IF;
END $$

DELIMITER ;


-- =====================================================================
-- E. FONCTIONS STOCKEES (3 fonctions) - cf. CM4 p.17
-- =====================================================================

DELIMITER $$

-- E.1 fn_workshop_participant_count
-- Retourne le nombre de participants inscrits a un atelier.
DROP FUNCTION IF EXISTS fn_workshop_participant_count $$
CREATE FUNCTION fn_workshop_participant_count(p_id_workshop INT)
RETURNS INT
DETERMINISTIC
READS SQL DATA
BEGIN
    DECLARE v_count INT;
    SELECT COUNT(*) INTO v_count
      FROM booking
      WHERE id_workshop = p_id_workshop;
    RETURN v_count;
END $$


-- E.2 fn_artwork_average_rating
-- Retourne la note moyenne d'une oeuvre (NULL si pas d'avis).
DROP FUNCTION IF EXISTS fn_artwork_average_rating $$
CREATE FUNCTION fn_artwork_average_rating(p_id_artwork INT)
RETURNS DECIMAL(3,2)
DETERMINISTIC
READS SQL DATA
BEGIN
    DECLARE v_avg DECIMAL(3,2);
    SELECT AVG(rating) INTO v_avg
      FROM review
      WHERE id_artwork = p_id_artwork;
    RETURN v_avg;
END $$


-- E.3 fn_artist_artwork_count
-- Retourne le nombre d'oeuvres d'un artiste.
DROP FUNCTION IF EXISTS fn_artist_artwork_count $$
CREATE FUNCTION fn_artist_artwork_count(p_id_artist INT)
RETURNS INT
DETERMINISTIC
READS SQL DATA
BEGIN
    DECLARE v_count INT;
    SELECT COUNT(*) INTO v_count
      FROM artwork
      WHERE id_artist = p_id_artist;
    RETURN v_count;
END $$

DELIMITER ;


-- =====================================================================
-- F. PROCEDURES STOCKEES (3 procedures) - cf. CM4 p.15
-- =====================================================================

DELIMITER $$

-- F.1 sp_create_workshop
-- Cree un atelier en s'assurant que l'artiste designe existe.
-- Si l'artiste est inactif, on le reactive (regle metier projet).
DROP PROCEDURE IF EXISTS sp_create_workshop $$
CREATE PROCEDURE sp_create_workshop(
    p_artist_email     VARCHAR(100),
    p_title            VARCHAR(150),
    p_date             DATETIME,
    p_duration_minutes INT,
    p_max_participants INT,
    p_price            DECIMAL(10,2),
    p_location         VARCHAR(150),
    p_level            VARCHAR(20)
)
BEGIN
    DECLARE v_id_artist INT;
    DECLARE v_active    BOOLEAN;

    -- Recherche de l'artiste par email
    SELECT id_artist, is_active
      INTO v_id_artist, v_active
      FROM artist
      WHERE contact_email = p_artist_email;

    IF v_id_artist IS NULL THEN
        SIGNAL SQLSTATE '45000'
          SET MESSAGE_TEXT = 'Aucun artiste trouve avec cet email.';
    END IF;

    -- Reactivation si necessaire
    IF v_active = FALSE THEN
        UPDATE artist
          SET is_active = TRUE
          WHERE id_artist = v_id_artist;
    END IF;

    -- Insertion de l'atelier (le trigger D.2 verifiera la date)
    INSERT INTO workshop
        (id_artist, title, date, duration_minutes,
         max_participants, price, location, description, level)
    VALUES
        (v_id_artist, p_title, p_date, p_duration_minutes,
         p_max_participants, p_price, p_location, NULL, p_level);
END $$


-- F.2 sp_book_workshop
-- Reservation simple. La contrainte UNIQUE et le trigger D.1
-- assurent l'integrite : en cas de violation, l'erreur SQL
-- remonte naturellement au client appelant.
DROP PROCEDURE IF EXISTS sp_book_workshop $$
CREATE PROCEDURE sp_book_workshop(
    p_id_member   INT,
    p_id_workshop INT
)
BEGIN
    INSERT INTO booking (id_member, id_workshop, payment_status)
        VALUES (p_id_member, p_id_workshop, 'PENDING');
END $$


-- F.3 sp_close_exhibition
-- Cloture une exposition : passe sa date de fin a aujourd'hui
-- et remet les oeuvres exposees en statut FOR_SALE (hors SOLD).
DROP PROCEDURE IF EXISTS sp_close_exhibition $$
CREATE PROCEDURE sp_close_exhibition(p_id_exhibition INT)
BEGIN
    -- 1. Mettre a jour la date de fin
    UPDATE exhibition
      SET end_date = CURDATE()
      WHERE id_exhibition = p_id_exhibition
        AND (end_date IS NULL OR end_date > CURDATE());

    -- 2. Remettre les oeuvres exposees en FOR_SALE (hors SOLD)
    UPDATE artwork a
      JOIN exhibition_artwork ea ON ea.id_artwork = a.id_artwork
      SET a.status = 'FOR_SALE'
      WHERE ea.id_exhibition = p_id_exhibition
        AND a.status = 'EXHIBITED';
END $$

DELIMITER ;
USE artconnect;

SET autocommit = 0;
SET SESSION TRANSACTION ISOLATION LEVEL REPEATABLE READ;


-- =====================================================================
-- SCENARIO 1 : INSCRIPTION D'UN MEMBRE A PLUSIEURS ATELIERS
-- (scenario explicitement demande par l'enonce du projet)
-- =====================================================================
-- Regle metier : un membre veut s'inscrire en une seule operation
-- atomique a 3 ateliers. Soit les 3 reservations passent, soit aucune.
-- Si l'un des ateliers est complet (trigger D.1) ou deja reserve
-- (UNIQUE(id_member, id_workshop)), tout est annule.

-- Etat avant la transaction (pour comparaison) :
SELECT '--- AVANT scenario 1 ---' AS step;
SELECT id_member, name FROM community_member WHERE email = 'jade.benoit@mail.fr';
SELECT id_workshop, title, fn_workshop_participant_count(id_workshop) AS nb_part
  FROM workshop ORDER BY id_workshop;
SELECT id_booking, id_member, id_workshop, payment_status FROM booking
  WHERE id_member = (SELECT id_member FROM community_member WHERE email='jade.benoit@mail.fr');

-- Cas 1a : succes (les 3 ateliers ont des places disponibles)
SELECT '--- 1a. Inscription multi-ateliers (COMMIT attendu) ---' AS step;

START TRANSACTION;

INSERT INTO booking (id_member, id_workshop, payment_status)
VALUES
  ((SELECT id_member   FROM community_member WHERE email='jade.benoit@mail.fr'),
   (SELECT id_workshop FROM workshop          WHERE title='Initiation peinture a l huile'),
   'PENDING');

INSERT INTO booking (id_member, id_workshop, payment_status)
VALUES
  ((SELECT id_member   FROM community_member WHERE email='jade.benoit@mail.fr'),
   (SELECT id_workshop FROM workshop          WHERE title='Photographie documentaire'),
   'PENDING');

-- Si arrive ici sans erreur, on valide :
COMMIT;

-- Verification (3 reservations doivent etre presentes pour Jade)
SELECT '--- 1a. APRES COMMIT ---' AS step;
SELECT b.id_booking, w.title, b.payment_status
  FROM booking b
  JOIN workshop w ON w.id_workshop = b.id_workshop
  WHERE b.id_member = (SELECT id_member FROM community_member WHERE email='jade.benoit@mail.fr');


-- Cas 1b : echec (un des ateliers est deja reserve par ce membre)
-- On reutilise volontairement le couple (Jade, "Initiation peinture")
-- deja insere au cas 1a, ce qui declenche le UNIQUE -> ROLLBACK attendu.
-- L'erreur SQL stoppe naturellement l'execution d'un script Workbench ;
-- pour rendre le ROLLBACK explicite et programmatique, on encapsule
-- le test dans une procedure dediee qui capture l'exception.
SELECT '--- 1b. Inscription qui doit echouer (ROLLBACK attendu) ---' AS step;

DELIMITER $$
DROP PROCEDURE IF EXISTS test_double_booking $$
CREATE PROCEDURE test_double_booking()
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SELECT 'ROLLBACK : la double reservation a bien ete refusee (UNIQUE).' AS resultat;
    END;

    START TRANSACTION;

    -- 1ere insertion valide : Jade a "Tournage ceramique"
    INSERT INTO booking (id_member, id_workshop, payment_status)
    VALUES
      ((SELECT id_member   FROM community_member WHERE email='jade.benoit@mail.fr'),
       (SELECT id_workshop FROM workshop          WHERE title='Tournage ceramique'),
       'PENDING');

    -- 2eme insertion : doublon volontaire (Jade est deja inscrite a
    -- "Initiation peinture" depuis le cas 1a) -> UNIQUE leve une erreur
    -- -> le HANDLER capture, ROLLBACK, et le 1er INSERT est annule.
    INSERT INTO booking (id_member, id_workshop, payment_status)
    VALUES
      ((SELECT id_member   FROM community_member WHERE email='jade.benoit@mail.fr'),
       (SELECT id_workshop FROM workshop          WHERE title='Initiation peinture a l huile'),
       'PENDING');

    COMMIT;
    SELECT 'COMMIT : aucune erreur (cas inattendu).' AS resultat;
END $$
DELIMITER ;

CALL test_double_booking();

-- Verification : Jade ne doit PAS avoir de reservation pour
-- "Tournage ceramique" (la 1ere insertion etait valide mais la
-- transaction entiere a ete annulee).
SELECT '--- 1b. APRES ROLLBACK : Tournage ceramique absent ---' AS step;
SELECT w.title
  FROM booking b
  JOIN workshop w ON w.id_workshop = b.id_workshop
  WHERE b.id_member = (SELECT id_member FROM community_member WHERE email='jade.benoit@mail.fr')
    AND w.title = 'Tournage ceramique';


-- =====================================================================
-- SCENARIO 2 : VENTE D'UNE OEUVRE = UPDATE STATUS + INSERT REVIEW
-- (atomicite entre deux tables : artwork + review)
-- =====================================================================
-- Regle metier : quand un membre achete une oeuvre, deux operations
-- doivent reussir ensemble :
--   1. Le statut de l'oeuvre passe a SOLD (UPDATE artwork)
--   2. Un avis "5/5 - Achete" est cree (INSERT review)
-- Si l'INSERT review echoue (ex: doublon UNIQUE), l'UPDATE doit etre
-- annule pour preserver la coherence.

DELIMITER $$
DROP PROCEDURE IF EXISTS test_buy_artwork $$
CREATE PROCEDURE test_buy_artwork(
    IN  p_member_email VARCHAR(100),
    IN  p_artwork_title VARCHAR(150),
    OUT p_outcome VARCHAR(100)
)
BEGIN
    DECLARE v_id_member  INT;
    DECLARE v_id_artwork INT;

    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_outcome = 'ROLLBACK : achat annule (probable conflit UNIQUE sur review).';
    END;

    SELECT id_member  INTO v_id_member
      FROM community_member WHERE email = p_member_email;
    SELECT id_artwork INTO v_id_artwork
      FROM artwork          WHERE title = p_artwork_title;

    IF v_id_member IS NULL OR v_id_artwork IS NULL THEN
        SET p_outcome = 'ECHEC : membre ou oeuvre introuvable.';
    ELSE
        START TRANSACTION;

        UPDATE artwork
          SET status = 'SOLD'
          WHERE id_artwork = v_id_artwork;

        INSERT INTO review (id_member, id_artwork, rating, comment)
          VALUES (v_id_member, v_id_artwork, 5, 'Oeuvre achetee, magnifique.');

        COMMIT;
        SET p_outcome = 'COMMIT : oeuvre vendue et avis enregistre.';
    END IF;
END $$
DELIMITER ;

-- Cas 2a : reussite (oeuvre Renard d hiver achetee par Paul)
SELECT '--- 2a. Achat reussi (COMMIT attendu) ---' AS step;
CALL test_buy_artwork('paul.morel@mail.fr', 'Renard d hiver', @res);
SELECT @res AS resultat;
SELECT id_artwork, title, status FROM artwork WHERE title = 'Renard d hiver';
-- Le trigger trg_artwork_status_on_sale a aussi loggue cet evenement
SELECT log_date, action_type, details
  FROM audit_log
  WHERE table_name = 'artwork' AND record_id = (SELECT id_artwork FROM artwork WHERE title='Renard d hiver')
  ORDER BY id_log DESC LIMIT 1;

-- Cas 2b : echec atomique (Paul a deja note "Cafe du matin" - non, c'est sarah)
-- Prenons Sarah qui a deja un avis sur "Cafe du matin" -> le 2e avis violera UNIQUE
SELECT '--- 2b. Achat dont la review echoue (ROLLBACK attendu) ---' AS step;
CALL test_buy_artwork('sarah.kassim@mail.fr', 'Cafe du matin', @res);
SELECT @res AS resultat;
-- Verification : "Cafe du matin" doit etre RESTE en FOR_SALE (pas SOLD)
-- car le ROLLBACK a annule l'UPDATE.
SELECT id_artwork, title, status FROM artwork WHERE title = 'Cafe du matin';


-- =====================================================================
-- SCENARIO 3 : INSCRIPTION QUI DECLENCHE LE TRIGGER DE CAPACITE
-- (atomicite entre une operation et une regle metier appliquee par trigger)
-- =====================================================================
-- L'atelier "Sculpture metal" a une capacite de 4 ; il y a deja
-- 3 reservations apres l'insert initial. On essaie d'inscrire 2 nouveaux
-- membres en une seule transaction. Le 1er passe (4/4), le 2e doit etre
-- refuse par le trigger -> ROLLBACK -> les 2 sont annulees.

DELIMITER $$
DROP PROCEDURE IF EXISTS test_capacity_overflow $$
CREATE PROCEDURE test_capacity_overflow(OUT p_outcome VARCHAR(150))
BEGIN
    DECLARE EXIT HANDLER FOR SQLEXCEPTION
    BEGIN
        ROLLBACK;
        SET p_outcome = 'ROLLBACK : capacite atelier atteinte, les 2 inscriptions sont annulees.';
    END;

    START TRANSACTION;

    -- 4eme inscription : passe (place 4/4)
    INSERT INTO booking (id_member, id_workshop, payment_status)
    VALUES
      ((SELECT id_member   FROM community_member WHERE email='benjamin.stern@mail.fr'),
       (SELECT id_workshop FROM workshop          WHERE title='Sculpture metal : projet personnel'),
       'PENDING');

    -- 5eme inscription : doit etre rejetee par trg_workshop_capacity_check
    INSERT INTO booking (id_member, id_workshop, payment_status)
    VALUES
      ((SELECT id_member   FROM community_member WHERE email='alice.fontaine@mail.fr'),
       (SELECT id_workshop FROM workshop          WHERE title='Sculpture metal : projet personnel'),
       'PENDING');

    COMMIT;
    SET p_outcome = 'COMMIT inattendu : le trigger n a pas declenche.';
END $$
DELIMITER ;

SELECT '--- 3. Test depassement de capacite (ROLLBACK attendu) ---' AS step;

-- Etat avant
SELECT 'Avant : nb participants Sculpture metal' AS info,
       fn_workshop_participant_count((SELECT id_workshop FROM workshop WHERE title='Sculpture metal : projet personnel')) AS nb;

CALL test_capacity_overflow(@res);
SELECT @res AS resultat;

-- Etat apres : doit etre identique a avant (3 participants)
SELECT 'Apres : nb participants Sculpture metal' AS info,
       fn_workshop_participant_count((SELECT id_workshop FROM workshop WHERE title='Sculpture metal : projet personnel')) AS nb;

-- Verification finale : ni Benjamin ni Alice ne sont inscrits
SELECT 'Inscriptions Benjamin + Alice a Sculpture metal (doit etre vide)' AS info;
SELECT cm.name, w.title, b.payment_status
  FROM booking b
  JOIN community_member cm ON cm.id_member = b.id_member
  JOIN workshop w           ON w.id_workshop = b.id_workshop
  WHERE w.title = 'Sculpture metal : projet personnel'
    AND cm.email IN ('benjamin.stern@mail.fr', 'alice.fontaine@mail.fr');


-- =====================================================================
-- NETTOYAGE DES PROCEDURES DE TEST
-- =====================================================================
DROP PROCEDURE IF EXISTS test_double_booking;
DROP PROCEDURE IF EXISTS test_buy_artwork;
DROP PROCEDURE IF EXISTS test_capacity_overflow;

SET autocommit = 1;
-- ============================================================
-- ArtConnect - Etape 4 : creation de l'utilisateur applicatif
-- ============================================================
-- A executer une seule fois, dans MySQL Workbench, connecte
-- en utilisateur 'root'. Apres execution, l'application Java
-- pourra se connecter avec les identifiants par defaut de
-- DatabaseConfig (artconnect_app / ArtConnect2026!).
--
-- Si l'utilisateur existait deja, le script est idempotent :
-- il droppe puis recree.
-- ============================================================

-- 1. Supprime l'utilisateur s'il existe deja (pour relance).
DROP USER IF EXISTS 'artconnect_app'@'localhost';

-- 2. Cree le compte applicatif.
CREATE USER 'artconnect_app'@'localhost'
    IDENTIFIED BY 'ArtConnect2026!';

-- 3. Donne les droits minimums utiles a l'application.
--    SELECT/INSERT/UPDATE/DELETE pour le CRUD ;
--    EXECUTE pour appeler les procedures et fonctions
--    creees a l'etape 3 (sp_book_workshop, fn_workshop_participant_count,
--    sp_close_exhibition, etc.).
GRANT SELECT, INSERT, UPDATE, DELETE, EXECUTE
    ON artconnect.* TO 'artconnect_app'@'localhost';

-- 4. Rafraichit le cache des privileges.
FLUSH PRIVILEGES;

-- 5. Verification : doit afficher les 5 droits ci-dessus.
SHOW GRANTS FOR 'artconnect_app'@'localhost';

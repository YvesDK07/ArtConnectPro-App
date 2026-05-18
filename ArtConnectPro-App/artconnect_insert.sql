USE artconnect;

-- Desactivation temporaire des FK pour permettre le TRUNCATE
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE exhibition_artwork;
TRUNCATE TABLE artwork_has_tag;
TRUNCATE TABLE member_discipline;
TRUNCATE TABLE artist_discipline;
TRUNCATE TABLE review;
TRUNCATE TABLE booking;
TRUNCATE TABLE workshop;
TRUNCATE TABLE exhibition;
TRUNCATE TABLE artwork;
TRUNCATE TABLE community_member;
TRUNCATE TABLE gallery;
TRUNCATE TABLE artwork_tag;
TRUNCATE TABLE discipline;
TRUNCATE TABLE artist;

SET FOREIGN_KEY_CHECKS = 1;


-- =====================================================================
-- 1. DISCIPLINES & TAGS (donnees de reference)
-- =====================================================================

INSERT INTO discipline (name) VALUES
  ('Painting'),
  ('Sculpture'),
  ('Photography'),
  ('Digital Art'),
  ('Illustration'),
  ('Ceramics'),
  ('Printmaking'),
  ('Mixed Media');

INSERT INTO artwork_tag (name) VALUES
  ('Abstract'),
  ('Modern'),
  ('Contemporary'),
  ('Portrait'),
  ('Landscape'),
  ('Minimalist'),
  ('Surreal'),
  ('Urban');


-- =====================================================================
-- 2. GALERIES (5 galeries parisiennes)
-- =====================================================================

INSERT INTO gallery (name, address, owner_name, opening_hours, contact_phone, website, rating) VALUES
  ('Galerie Lumiere',  '12 rue de Seine, 75006 Paris',           'Claire Vasseur',     'Mar-Sam 11h-19h',     '0142345678', 'https://galerie-lumiere.fr',   4.50),
  ('Atelier 9',        '9 rue Oberkampf, 75011 Paris',           'Marc Lefevre',       'Mer-Dim 14h-20h',     '0148229911', 'https://atelier9.fr',          4.20),
  ('Le Marais Modern', '34 rue des Archives, 75004 Paris',       'Sophie Marchand',    'Lun-Sam 10h-18h',     '0144612233', 'https://lemarais-modern.com',  4.80),
  ('Espace Bastille',  '5 boulevard Richard Lenoir, 75011 Paris','Julien Bertrand',    'Mar-Dim 12h-19h',     '0143575544', 'https://espace-bastille.fr',   3.90),
  ('Galerie Nord',     '88 rue La Fayette, 75009 Paris',         'Emma Rousseau',      'Mar-Sam 11h-18h30',   '0148789900', 'https://galerie-nord.com',     4.10);


-- =====================================================================
-- 3. ARTISTES (8 artistes, mix de generations et de villes)
-- =====================================================================

INSERT INTO artist (name, bio, birth_year, contact_email, phone, city, website, social_media, is_active) VALUES
  ('Eloise Marchetti',  'Peintre figurative inspiree par le quotidien parisien.',                  1985, 'eloise.marchetti@artmail.fr', '0612345678', 'Paris',     'https://eloise-marchetti.art', '@eloise.peint',     TRUE),
  ('Hugo Tanaka',       'Sculpteur travaillant le metal et la lumiere, formation aux Beaux-Arts.', 1978, 'hugo.tanaka@artmail.fr',      '0623456789', 'Lyon',      'https://hugotanaka.fr',        '@hugo.tanaka',      TRUE),
  ('Lila Bensaid',      'Photographe documentaire, series sur les villes du sud.',                 1992, 'lila.bensaid@artmail.fr',     '0634567890', 'Marseille', 'https://lila-bensaid.photo',   '@lila.shoots',      TRUE),
  ('Theo Dubreuil',     'Artiste numerique, travaille avec des outils generatifs.',                1996, 'theo.dubreuil@artmail.fr',    '0645678901', 'Paris',     'https://theodubreuil.io',      '@theo.gen',         TRUE),
  ('Margot Lacombe',    'Illustratrice jeunesse et editoriale, technique mixte aquarelle/encre.',  1988, 'margot.lacombe@artmail.fr',   '0656789012', 'Bordeaux',  'https://margotlacombe.com',    '@margot.draws',     TRUE),
  ('Jean Pereira',      'Ceramiste contemporain, pieces uniques tournees a la main.',              1965, 'jean.pereira@artmail.fr',     '0667890123', 'Nantes',    'https://jeanpereira-ceram.fr', '@jpereira.ceram',   TRUE),
  ('Camille Roux',      'Graveur et imprimeur, atelier en Bretagne.',                              1972, 'camille.roux@artmail.fr',     '0678901234', 'Rennes',    'https://camille-roux.fr',      '@camille.print',    TRUE),
  ('Nina Ostrowski',    'Artiste mixte media, installations et collages a grande echelle.',        1983, 'nina.ostrowski@artmail.fr',   '0689012345', 'Paris',     NULL,                           '@nina.mixmedia',    TRUE);


-- =====================================================================
-- 4. MEMBRES DE LA COMMUNAUTE (12 membres, mix free/premium)
-- =====================================================================

INSERT INTO community_member (email, name, birth_year, phone, city, membership_type) VALUES
  ('paul.morel@mail.fr',       'Paul Morel',        1990, '0701020304', 'Paris',     'premium'),
  ('sarah.kassim@mail.fr',     'Sarah Kassim',      1995, '0701020305', 'Paris',     'free'),
  ('antoine.berger@mail.fr',   'Antoine Berger',    1982, '0701020306', 'Lyon',      'premium'),
  ('maeva.gomes@mail.fr',      'Maeva Gomes',       2000, '0701020307', 'Marseille', 'free'),
  ('lucas.fevrier@mail.fr',    'Lucas Fevrier',     1987, '0701020308', 'Paris',     'free'),
  ('chloe.duval@mail.fr',      'Chloe Duval',       1993, '0701020309', 'Bordeaux',  'premium'),
  ('benjamin.stern@mail.fr',   'Benjamin Stern',    1975, '0701020310', 'Paris',     'free'),
  ('ines.chevalier@mail.fr',   'Ines Chevalier',    1998, '0701020311', 'Nantes',    'premium'),
  ('rafael.silvestri@mail.fr', 'Rafael Silvestri',  1985, '0701020312', 'Paris',     'free'),
  ('jade.benoit@mail.fr',      'Jade Benoit',       2002, '0701020313', 'Rennes',    'free'),
  ('oscar.delaunay@mail.fr',   'Oscar Delaunay',    1979, '0701020314', 'Lyon',      'premium'),
  ('alice.fontaine@mail.fr',   'Alice Fontaine',    1991, '0701020315', 'Paris',     'free');


-- =====================================================================
-- 5. OEUVRES (15 oeuvres, statuts varies)
-- Les FK artiste sont resolues par sous-requete sur le nom (script idempotent)
-- =====================================================================

INSERT INTO artwork (id_artist, title, creation_year, type, medium, dimensions, description, price, status) VALUES
  ((SELECT id_artist FROM artist WHERE name='Eloise Marchetti'), 'Cafe du matin',        2022, 'painting',   'oil',        '60x80cm',     'Scene de cafe parisien, lumiere de l aube.',           1850.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Eloise Marchetti'), 'Marche aux fleurs',    2023, 'painting',   'oil',        '70x90cm',     'Etude des etals du marche aux fleurs de la Cite.',     2400.00, 'EXHIBITED'),
  ((SELECT id_artist FROM artist WHERE name='Hugo Tanaka'),       'Equilibre I',          2021, 'sculpture',  'steel',      '120x40x40cm', 'Sculpture en acier brosse en equilibre dynamique.',    5800.00, 'SOLD'),
  ((SELECT id_artist FROM artist WHERE name='Hugo Tanaka'),       'Equilibre II',         2022, 'sculpture',  'steel',      '140x40x40cm', 'Suite de Equilibre I, plus haute, plus elancee.',      6200.00, 'EXHIBITED'),
  ((SELECT id_artist FROM artist WHERE name='Lila Bensaid'),      'Ruelle de Marseille',  2024, 'photography','print',      '40x60cm',     'Tirage argentique numerote 3/15.',                      450.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Lila Bensaid'),      'Cargo a quai',         2024, 'photography','print',      '50x70cm',     'Tirage couleur, port autonome de Marseille.',           520.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Theo Dubreuil'),     'Flux 03',              2025, 'digital art','print',      '60x60cm',     'Image generative imprimee, edition limitee 5/10.',      380.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Theo Dubreuil'),     'Reseau dense',         2025, 'digital art','print',      '80x80cm',     'Composition generative dense, sortie sur dibond.',     1100.00, 'EXHIBITED'),
  ((SELECT id_artist FROM artist WHERE name='Margot Lacombe'),    'Lievre des bois',      2023, 'illustration','watercolor','30x40cm',     'Illustration originale tiree d un livre jeunesse.',     280.00, 'SOLD'),
  ((SELECT id_artist FROM artist WHERE name='Margot Lacombe'),    'Renard d hiver',       2024, 'illustration','watercolor','30x40cm',     'Illustration originale, encre et aquarelle.',           320.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Jean Pereira'),      'Vase grand feu',       2022, 'ceramics',   'stoneware',  '35x20cm',     'Piece unique tournee, email cendre, cuisson 1280C.',    480.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Jean Pereira'),      'Bols nidification',    2023, 'ceramics',   'stoneware',  'set de 3',    'Trois bols imbriques, glacure feldspathique.',          240.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Camille Roux'),      'Foret 7',              2024, 'printmaking','etching',    '40x50cm',     'Eau-forte tiree a 25 exemplaires.',                     180.00, 'FOR_SALE'),
  ((SELECT id_artist FROM artist WHERE name='Nina Ostrowski'),    'Carnet d errances',    2023, 'mixed media','collage',    '100x70cm',    'Collage compose de tickets, photos et fragments.',     1450.00, 'EXHIBITED'),
  ((SELECT id_artist FROM artist WHERE name='Nina Ostrowski'),    'Memoire courte',       2024, 'mixed media','collage',    '120x80cm',    'Installation murale, materiaux mixtes sur toile.',     1800.00, 'FOR_SALE');


-- =====================================================================
-- 6. EXPOSITIONS + LIAISON EXPO-OEUVRES (5 expositions)
-- =====================================================================

INSERT INTO exhibition (id_gallery, title, start_date, end_date, description, curator_name, theme) VALUES
  ((SELECT id_gallery FROM gallery WHERE name='Galerie Lumiere'),  'Quotidiens',           '2026-04-12', '2026-06-15', 'Regards croises sur la vie urbaine.',                  'Claire Vasseur',  'Vie urbaine'),
  ((SELECT id_gallery FROM gallery WHERE name='Le Marais Modern'), 'Equilibres',           '2026-05-01', '2026-07-30', 'Sculptures en metal et tensions formelles.',           'Sophie Marchand', 'Sculpture contemporaine'),
  ((SELECT id_gallery FROM gallery WHERE name='Atelier 9'),        'Generations',          '2026-06-10', '2026-08-20', 'Dialogue entre art numerique et collage.',             'Marc Lefevre',    'Art numerique'),
  ((SELECT id_gallery FROM gallery WHERE name='Espace Bastille'),  'Memoires',             '2025-09-05', '2025-12-15', 'Exposition collective sur la memoire.',                'Julien Bertrand', 'Memoire'),
  ((SELECT id_gallery FROM gallery WHERE name='Galerie Nord'),     'Nord/Sud',             '2025-02-01', '2025-04-30', 'Photographies du Sud confrontees au Nord.',            'Emma Rousseau',   'Photographie');

INSERT INTO exhibition_artwork (id_exhibition, id_artwork) VALUES
  ((SELECT id_exhibition FROM exhibition WHERE title='Quotidiens'),  (SELECT id_artwork FROM artwork WHERE title='Marche aux fleurs')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Quotidiens'),  (SELECT id_artwork FROM artwork WHERE title='Cafe du matin')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Equilibres'),  (SELECT id_artwork FROM artwork WHERE title='Equilibre II')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Equilibres'),  (SELECT id_artwork FROM artwork WHERE title='Equilibre I')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Generations'), (SELECT id_artwork FROM artwork WHERE title='Reseau dense')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Generations'), (SELECT id_artwork FROM artwork WHERE title='Flux 03')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Generations'), (SELECT id_artwork FROM artwork WHERE title='Carnet d errances')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Memoires'),    (SELECT id_artwork FROM artwork WHERE title='Carnet d errances')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Nord/Sud'),    (SELECT id_artwork FROM artwork WHERE title='Ruelle de Marseille')),
  ((SELECT id_exhibition FROM exhibition WHERE title='Nord/Sud'),    (SELECT id_artwork FROM artwork WHERE title='Cargo a quai'));


-- =====================================================================
-- 7. ATELIERS (6 ateliers : 3 a venir, 3 passes)
-- =====================================================================

INSERT INTO workshop (id_artist, title, date, duration_minutes, max_participants, price, location, description, level) VALUES
  ((SELECT id_artist FROM artist WHERE name='Eloise Marchetti'), 'Initiation peinture a l huile',         '2026-06-20 14:00:00', 180, 8,  85.00,  'Atelier 17, Paris 11e',         'Decouverte des techniques fondamentales de la peinture a l huile.',      'beginner'),
  ((SELECT id_artist FROM artist WHERE name='Hugo Tanaka'),       'Sculpture metal : projet personnel',   '2026-07-05 10:00:00', 360, 4,  220.00, 'Atelier Tanaka, Lyon 3e',        'Atelier intensif autour d un projet metal personnel encadre.',           'advanced'),
  ((SELECT id_artist FROM artist WHERE name='Lila Bensaid'),      'Photographie documentaire',            '2026-08-10 09:30:00', 240, 6,  130.00, 'Studio Bensaid, Marseille',      'Methodes de prise de vue et editing pour la photo documentaire.',        'intermediate'),
  ((SELECT id_artist FROM artist WHERE name='Margot Lacombe'),    'Aquarelle naturaliste',                '2025-11-08 14:00:00', 180, 10, 70.00,  'Mediatheque, Bordeaux',          'Premiere approche de l aquarelle autour d un sujet anime.',              'beginner'),
  ((SELECT id_artist FROM artist WHERE name='Jean Pereira'),      'Tournage ceramique',                   '2025-10-12 09:00:00', 300, 5,  150.00, 'Atelier Pereira, Nantes',        'Tournage manuel de bols et vases, du centrage au demoulage.',            'intermediate'),
  ((SELECT id_artist FROM artist WHERE name='Theo Dubreuil'),     'Atelier art generatif',                '2025-12-15 18:00:00', 120, 12, 45.00,  'Espace numerique, Paris 11e',    'Decouverte de TouchDesigner et p5.js pour creer des images generatives.','beginner');


-- =====================================================================
-- 8. RESERVATIONS (15 reservations, statuts varies)
-- L atelier "Sculpture metal" est presque plein (3/4)
-- =====================================================================

INSERT INTO booking (id_member, id_workshop, booking_date, payment_status) VALUES
  -- Atelier "Initiation peinture" (8 places, 4 reserves)
  ((SELECT id_member FROM community_member WHERE email='paul.morel@mail.fr'),     (SELECT id_workshop FROM workshop WHERE title='Initiation peinture a l huile'), '2026-04-02 10:15:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='sarah.kassim@mail.fr'),   (SELECT id_workshop FROM workshop WHERE title='Initiation peinture a l huile'), '2026-04-05 18:42:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='lucas.fevrier@mail.fr'),  (SELECT id_workshop FROM workshop WHERE title='Initiation peinture a l huile'), '2026-04-12 09:00:00', 'PENDING'),
  ((SELECT id_member FROM community_member WHERE email='alice.fontaine@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Initiation peinture a l huile'), '2026-04-15 21:33:00', 'PAID'),

  -- Atelier "Sculpture metal" (4 places, 3 reserves -> presque plein)
  ((SELECT id_member FROM community_member WHERE email='antoine.berger@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Sculpture metal : projet personnel'), '2026-04-20 12:00:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='oscar.delaunay@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Sculpture metal : projet personnel'), '2026-04-22 14:30:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='paul.morel@mail.fr'),     (SELECT id_workshop FROM workshop WHERE title='Sculpture metal : projet personnel'), '2026-04-25 11:11:00', 'PENDING'),

  -- Atelier "Photo documentaire" (6 places, 2 reserves)
  ((SELECT id_member FROM community_member WHERE email='maeva.gomes@mail.fr'),    (SELECT id_workshop FROM workshop WHERE title='Photographie documentaire'), '2026-04-29 16:20:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='rafael.silvestri@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Photographie documentaire'), '2026-05-01 19:00:00', 'PENDING'),

  -- Atelier "Aquarelle" passe (10 places, 3 reserves)
  ((SELECT id_member FROM community_member WHERE email='chloe.duval@mail.fr'),    (SELECT id_workshop FROM workshop WHERE title='Aquarelle naturaliste'), '2025-10-15 14:00:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='jade.benoit@mail.fr'),    (SELECT id_workshop FROM workshop WHERE title='Aquarelle naturaliste'), '2025-10-20 10:30:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='ines.chevalier@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Aquarelle naturaliste'), '2025-10-22 11:15:00', 'CANCELLED'),

  -- Atelier "Tournage ceramique" passe (5 places, 2 reserves)
  ((SELECT id_member FROM community_member WHERE email='ines.chevalier@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Tournage ceramique'), '2025-09-25 09:00:00', 'PAID'),
  ((SELECT id_member FROM community_member WHERE email='benjamin.stern@mail.fr'), (SELECT id_workshop FROM workshop WHERE title='Tournage ceramique'), '2025-09-28 14:00:00', 'PAID'),

  -- Atelier "Art generatif" passe (12 places, 1 reserve)
  ((SELECT id_member FROM community_member WHERE email='sarah.kassim@mail.fr'),   (SELECT id_workshop FROM workshop WHERE title='Atelier art generatif'), '2025-12-01 20:00:00', 'PAID');


-- =====================================================================
-- 9. AVIS (12 avis, notes 1 a 5, certains sans commentaire)
-- =====================================================================

INSERT INTO review (id_member, id_artwork, rating, comment, review_date) VALUES
  ((SELECT id_member FROM community_member WHERE email='paul.morel@mail.fr'),       (SELECT id_artwork FROM artwork WHERE title='Cafe du matin'),       5, 'Une lumiere extraordinaire, on s y croirait.',                '2026-04-15'),
  ((SELECT id_member FROM community_member WHERE email='sarah.kassim@mail.fr'),     (SELECT id_artwork FROM artwork WHERE title='Cafe du matin'),       4, NULL,                                                            '2026-04-18'),
  ((SELECT id_member FROM community_member WHERE email='antoine.berger@mail.fr'),   (SELECT id_artwork FROM artwork WHERE title='Equilibre II'),        5, 'Piece magnifique, presence incroyable dans l espace.',          '2026-05-02'),
  ((SELECT id_member FROM community_member WHERE email='maeva.gomes@mail.fr'),      (SELECT id_artwork FROM artwork WHERE title='Ruelle de Marseille'), 5, 'Fait remonter tellement de souvenirs.',                         '2026-03-22'),
  ((SELECT id_member FROM community_member WHERE email='lucas.fevrier@mail.fr'),    (SELECT id_artwork FROM artwork WHERE title='Flux 03'),             3, 'Interessant mais un peu froid pour mon gout.',                  '2026-04-10'),
  ((SELECT id_member FROM community_member WHERE email='chloe.duval@mail.fr'),      (SELECT id_artwork FROM artwork WHERE title='Renard d hiver'),      5, 'Un coup de coeur immediat.',                                     '2026-02-14'),
  ((SELECT id_member FROM community_member WHERE email='benjamin.stern@mail.fr'),   (SELECT id_artwork FROM artwork WHERE title='Vase grand feu'),      4, 'Tres belle piece, fini soigne.',                                '2025-11-30'),
  ((SELECT id_member FROM community_member WHERE email='ines.chevalier@mail.fr'),   (SELECT id_artwork FROM artwork WHERE title='Vase grand feu'),      5, NULL,                                                            '2025-12-05'),
  ((SELECT id_member FROM community_member WHERE email='rafael.silvestri@mail.fr'), (SELECT id_artwork FROM artwork WHERE title='Carnet d errances'),   4, 'Composition dense, beaucoup a regarder.',                        '2026-01-18'),
  ((SELECT id_member FROM community_member WHERE email='jade.benoit@mail.fr'),      (SELECT id_artwork FROM artwork WHERE title='Foret 7'),             3, NULL,                                                            '2026-02-08'),
  ((SELECT id_member FROM community_member WHERE email='oscar.delaunay@mail.fr'),   (SELECT id_artwork FROM artwork WHERE title='Equilibre II'),        4, 'Belle tension dans la forme.',                                   '2026-05-04'),
  ((SELECT id_member FROM community_member WHERE email='alice.fontaine@mail.fr'),   (SELECT id_artwork FROM artwork WHERE title='Memoire courte'),      2, 'Trop charge a mon gout, je n ai pas accroche.',                 '2026-04-05');


-- =====================================================================
-- 10. LIAISONS N-N : artist_discipline, member_discipline, artwork_has_tag
-- =====================================================================

-- 10.1 artist_discipline : chaque artiste pratique 1 a 3 disciplines
INSERT INTO artist_discipline (id_artist, id_discipline) VALUES
  ((SELECT id_artist FROM artist WHERE name='Eloise Marchetti'), (SELECT id_discipline FROM discipline WHERE name='Painting')),
  ((SELECT id_artist FROM artist WHERE name='Eloise Marchetti'), (SELECT id_discipline FROM discipline WHERE name='Illustration')),
  ((SELECT id_artist FROM artist WHERE name='Hugo Tanaka'),       (SELECT id_discipline FROM discipline WHERE name='Sculpture')),
  ((SELECT id_artist FROM artist WHERE name='Lila Bensaid'),      (SELECT id_discipline FROM discipline WHERE name='Photography')),
  ((SELECT id_artist FROM artist WHERE name='Theo Dubreuil'),     (SELECT id_discipline FROM discipline WHERE name='Digital Art')),
  ((SELECT id_artist FROM artist WHERE name='Theo Dubreuil'),     (SELECT id_discipline FROM discipline WHERE name='Mixed Media')),
  ((SELECT id_artist FROM artist WHERE name='Margot Lacombe'),    (SELECT id_discipline FROM discipline WHERE name='Illustration')),
  ((SELECT id_artist FROM artist WHERE name='Margot Lacombe'),    (SELECT id_discipline FROM discipline WHERE name='Painting')),
  ((SELECT id_artist FROM artist WHERE name='Jean Pereira'),      (SELECT id_discipline FROM discipline WHERE name='Ceramics')),
  ((SELECT id_artist FROM artist WHERE name='Camille Roux'),      (SELECT id_discipline FROM discipline WHERE name='Printmaking')),
  ((SELECT id_artist FROM artist WHERE name='Camille Roux'),      (SELECT id_discipline FROM discipline WHERE name='Illustration')),
  ((SELECT id_artist FROM artist WHERE name='Nina Ostrowski'),    (SELECT id_discipline FROM discipline WHERE name='Mixed Media')),
  ((SELECT id_artist FROM artist WHERE name='Nina Ostrowski'),    (SELECT id_discipline FROM discipline WHERE name='Painting')),
  ((SELECT id_artist FROM artist WHERE name='Nina Ostrowski'),    (SELECT id_discipline FROM discipline WHERE name='Photography'));

-- 10.2 member_discipline : chaque membre suit 1 a 2 disciplines preferees
INSERT INTO member_discipline (id_member, id_discipline) VALUES
  ((SELECT id_member FROM community_member WHERE email='paul.morel@mail.fr'),       (SELECT id_discipline FROM discipline WHERE name='Painting')),
  ((SELECT id_member FROM community_member WHERE email='paul.morel@mail.fr'),       (SELECT id_discipline FROM discipline WHERE name='Sculpture')),
  ((SELECT id_member FROM community_member WHERE email='sarah.kassim@mail.fr'),     (SELECT id_discipline FROM discipline WHERE name='Digital Art')),
  ((SELECT id_member FROM community_member WHERE email='antoine.berger@mail.fr'),   (SELECT id_discipline FROM discipline WHERE name='Sculpture')),
  ((SELECT id_member FROM community_member WHERE email='maeva.gomes@mail.fr'),      (SELECT id_discipline FROM discipline WHERE name='Photography')),
  ((SELECT id_member FROM community_member WHERE email='lucas.fevrier@mail.fr'),    (SELECT id_discipline FROM discipline WHERE name='Painting')),
  ((SELECT id_member FROM community_member WHERE email='chloe.duval@mail.fr'),      (SELECT id_discipline FROM discipline WHERE name='Illustration')),
  ((SELECT id_member FROM community_member WHERE email='chloe.duval@mail.fr'),      (SELECT id_discipline FROM discipline WHERE name='Painting')),
  ((SELECT id_member FROM community_member WHERE email='benjamin.stern@mail.fr'),   (SELECT id_discipline FROM discipline WHERE name='Ceramics')),
  ((SELECT id_member FROM community_member WHERE email='ines.chevalier@mail.fr'),   (SELECT id_discipline FROM discipline WHERE name='Ceramics')),
  ((SELECT id_member FROM community_member WHERE email='rafael.silvestri@mail.fr'), (SELECT id_discipline FROM discipline WHERE name='Mixed Media')),
  ((SELECT id_member FROM community_member WHERE email='jade.benoit@mail.fr'),      (SELECT id_discipline FROM discipline WHERE name='Printmaking')),
  ((SELECT id_member FROM community_member WHERE email='oscar.delaunay@mail.fr'),   (SELECT id_discipline FROM discipline WHERE name='Sculpture')),
  ((SELECT id_member FROM community_member WHERE email='alice.fontaine@mail.fr'),   (SELECT id_discipline FROM discipline WHERE name='Mixed Media'));

-- 10.3 artwork_has_tag : chaque oeuvre porte 1 a 3 tags
INSERT INTO artwork_has_tag (id_artwork, id_tag) VALUES
  ((SELECT id_artwork FROM artwork WHERE title='Cafe du matin'),       (SELECT id_tag FROM artwork_tag WHERE name='Urban')),
  ((SELECT id_artwork FROM artwork WHERE title='Cafe du matin'),       (SELECT id_tag FROM artwork_tag WHERE name='Contemporary')),
  ((SELECT id_artwork FROM artwork WHERE title='Marche aux fleurs'),   (SELECT id_tag FROM artwork_tag WHERE name='Urban')),
  ((SELECT id_artwork FROM artwork WHERE title='Marche aux fleurs'),   (SELECT id_tag FROM artwork_tag WHERE name='Modern')),
  ((SELECT id_artwork FROM artwork WHERE title='Equilibre I'),         (SELECT id_tag FROM artwork_tag WHERE name='Abstract')),
  ((SELECT id_artwork FROM artwork WHERE title='Equilibre I'),         (SELECT id_tag FROM artwork_tag WHERE name='Minimalist')),
  ((SELECT id_artwork FROM artwork WHERE title='Equilibre II'),        (SELECT id_tag FROM artwork_tag WHERE name='Abstract')),
  ((SELECT id_artwork FROM artwork WHERE title='Equilibre II'),        (SELECT id_tag FROM artwork_tag WHERE name='Minimalist')),
  ((SELECT id_artwork FROM artwork WHERE title='Equilibre II'),        (SELECT id_tag FROM artwork_tag WHERE name='Contemporary')),
  ((SELECT id_artwork FROM artwork WHERE title='Ruelle de Marseille'), (SELECT id_tag FROM artwork_tag WHERE name='Urban')),
  ((SELECT id_artwork FROM artwork WHERE title='Cargo a quai'),        (SELECT id_tag FROM artwork_tag WHERE name='Urban')),
  ((SELECT id_artwork FROM artwork WHERE title='Cargo a quai'),        (SELECT id_tag FROM artwork_tag WHERE name='Landscape')),
  ((SELECT id_artwork FROM artwork WHERE title='Flux 03'),             (SELECT id_tag FROM artwork_tag WHERE name='Abstract')),
  ((SELECT id_artwork FROM artwork WHERE title='Flux 03'),             (SELECT id_tag FROM artwork_tag WHERE name='Modern')),
  ((SELECT id_artwork FROM artwork WHERE title='Reseau dense'),        (SELECT id_tag FROM artwork_tag WHERE name='Abstract')),
  ((SELECT id_artwork FROM artwork WHERE title='Reseau dense'),        (SELECT id_tag FROM artwork_tag WHERE name='Surreal')),
  ((SELECT id_artwork FROM artwork WHERE title='Lievre des bois'),     (SELECT id_tag FROM artwork_tag WHERE name='Portrait')),
  ((SELECT id_artwork FROM artwork WHERE title='Renard d hiver'),      (SELECT id_tag FROM artwork_tag WHERE name='Portrait')),
  ((SELECT id_artwork FROM artwork WHERE title='Renard d hiver'),      (SELECT id_tag FROM artwork_tag WHERE name='Landscape')),
  ((SELECT id_artwork FROM artwork WHERE title='Vase grand feu'),      (SELECT id_tag FROM artwork_tag WHERE name='Minimalist')),
  ((SELECT id_artwork FROM artwork WHERE title='Bols nidification'),   (SELECT id_tag FROM artwork_tag WHERE name='Minimalist')),
  ((SELECT id_artwork FROM artwork WHERE title='Foret 7'),             (SELECT id_tag FROM artwork_tag WHERE name='Landscape')),
  ((SELECT id_artwork FROM artwork WHERE title='Carnet d errances'),   (SELECT id_tag FROM artwork_tag WHERE name='Surreal')),
  ((SELECT id_artwork FROM artwork WHERE title='Carnet d errances'),   (SELECT id_tag FROM artwork_tag WHERE name='Contemporary')),
  ((SELECT id_artwork FROM artwork WHERE title='Memoire courte'),      (SELECT id_tag FROM artwork_tag WHERE name='Surreal')),
  ((SELECT id_artwork FROM artwork WHERE title='Memoire courte'),      (SELECT id_tag FROM artwork_tag WHERE name='Contemporary'));


-- =====================================================================
-- FIN DU SCRIPT D'INSERTION
-- =====================================================================
-- Pour verifier rapidement :
--   SELECT 'artist'        AS table_name, COUNT(*) AS n FROM artist
--   UNION ALL SELECT 'artwork',          COUNT(*) FROM artwork
--   UNION ALL SELECT 'gallery',          COUNT(*) FROM gallery
--   UNION ALL SELECT 'exhibition',       COUNT(*) FROM exhibition
--   UNION ALL SELECT 'workshop',         COUNT(*) FROM workshop
--   UNION ALL SELECT 'community_member', COUNT(*) FROM community_member
--   UNION ALL SELECT 'booking',          COUNT(*) FROM booking
--   UNION ALL SELECT 'review',           COUNT(*) FROM review;

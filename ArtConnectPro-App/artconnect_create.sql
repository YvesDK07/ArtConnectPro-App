DROP DATABASE IF EXISTS artconnect;
CREATE DATABASE artconnect CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE artconnect;

-- =====================================================================
-- 1. ENTITES PRINCIPALES (sans dependances)
-- =====================================================================

CREATE TABLE artist (
    id_artist        INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(100)  NOT NULL,
    bio              TEXT,
    birth_year       INT,
    contact_email    VARCHAR(100)  UNIQUE,
    phone            VARCHAR(20),
    city             VARCHAR(50),
    website          VARCHAR(150),
    social_media     VARCHAR(100),
    is_active        BOOLEAN       NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_artist_birth_year CHECK (birth_year IS NULL OR birth_year BETWEEN 1800 AND 2030)
) ENGINE=InnoDB;

CREATE TABLE discipline (
    id_discipline    INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(50)   NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE artwork_tag (
    id_tag           INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(50)   NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE gallery (
    id_gallery       INT AUTO_INCREMENT PRIMARY KEY,
    name             VARCHAR(100)  NOT NULL,
    address          VARCHAR(200),
    owner_name       VARCHAR(100),
    opening_hours    VARCHAR(100),
    contact_phone    VARCHAR(20),
    website          VARCHAR(150),
    rating           DECIMAL(3,2)  DEFAULT 0.00,
    CONSTRAINT chk_gallery_rating CHECK (rating BETWEEN 0 AND 5)
) ENGINE=InnoDB;

CREATE TABLE community_member (
    id_member        INT AUTO_INCREMENT PRIMARY KEY,
    email            VARCHAR(100)  NOT NULL UNIQUE,
    name             VARCHAR(100)  NOT NULL,
    birth_year       INT,
    phone            VARCHAR(20),
    city             VARCHAR(50),
    membership_type  VARCHAR(20)   DEFAULT 'free',
    CONSTRAINT chk_member_membership CHECK (membership_type IN ('free', 'premium'))
) ENGINE=InnoDB;

-- =====================================================================
-- 2. ENTITES AVEC CLES ETRANGERES (dependances 1..N)
-- =====================================================================

CREATE TABLE artwork (
    id_artwork       INT AUTO_INCREMENT PRIMARY KEY,
    id_artist        INT           NOT NULL,
    title            VARCHAR(150)  NOT NULL,
    creation_year    INT,
    type             VARCHAR(50),
    medium           VARCHAR(50),
    dimensions       VARCHAR(50),
    description      TEXT,
    price            DECIMAL(12,2) DEFAULT 0.00,
    status           ENUM('FOR_SALE', 'SOLD', 'EXHIBITED') NOT NULL DEFAULT 'FOR_SALE',
    CONSTRAINT fk_artwork_artist
        FOREIGN KEY (id_artist) REFERENCES artist(id_artist)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_artwork_price CHECK (price >= 0)
) ENGINE=InnoDB;

CREATE TABLE exhibition (
    id_exhibition    INT AUTO_INCREMENT PRIMARY KEY,
    id_gallery       INT           NOT NULL,
    title            VARCHAR(150)  NOT NULL,
    start_date       DATE          NOT NULL,
    end_date         DATE,
    description      TEXT,
    curator_name     VARCHAR(100),
    theme            VARCHAR(100),
    CONSTRAINT fk_exhibition_gallery
        FOREIGN KEY (id_gallery) REFERENCES gallery(id_gallery)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_exhibition_dates CHECK (end_date IS NULL OR end_date >= start_date)
) ENGINE=InnoDB;

CREATE TABLE workshop (
    id_workshop       INT AUTO_INCREMENT PRIMARY KEY,
    id_artist         INT           NOT NULL,
    title             VARCHAR(150)  NOT NULL,
    date              DATETIME      NOT NULL,
    duration_minutes  INT           DEFAULT 60,
    max_participants  INT           DEFAULT 10,
    price             DECIMAL(10,2) DEFAULT 0.00,
    location          VARCHAR(150),
    description       TEXT,
    level             VARCHAR(20),
    CONSTRAINT fk_workshop_artist
        FOREIGN KEY (id_artist) REFERENCES artist(id_artist)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT chk_workshop_level CHECK (level IS NULL OR level IN ('beginner', 'intermediate', 'advanced')),
    CONSTRAINT chk_workshop_max CHECK (max_participants > 0),
    CONSTRAINT chk_workshop_price CHECK (price >= 0)
) ENGINE=InnoDB;

-- =====================================================================
-- 3. ENTITES ASSOCIATIVES (avec attributs propres)
-- =====================================================================

CREATE TABLE booking (
    id_booking       INT AUTO_INCREMENT PRIMARY KEY,
    id_member        INT           NOT NULL,
    id_workshop      INT           NOT NULL,
    booking_date     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_status   VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    CONSTRAINT fk_booking_member
        FOREIGN KEY (id_member) REFERENCES community_member(id_member)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_booking_workshop
        FOREIGN KEY (id_workshop) REFERENCES workshop(id_workshop)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_booking_status CHECK (payment_status IN ('PENDING', 'PAID', 'CANCELLED')),
    CONSTRAINT uq_booking_member_workshop UNIQUE (id_member, id_workshop)
) ENGINE=InnoDB;

CREATE TABLE review (
    id_review        INT AUTO_INCREMENT PRIMARY KEY,
    id_member        INT           NOT NULL,
    id_artwork       INT           NOT NULL,
    rating           INT           NOT NULL,
    comment          TEXT,
    review_date      DATE          NOT NULL DEFAULT (CURRENT_DATE),
    CONSTRAINT fk_review_member
        FOREIGN KEY (id_member) REFERENCES community_member(id_member)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_review_artwork
        FOREIGN KEY (id_artwork) REFERENCES artwork(id_artwork)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5),
    CONSTRAINT uq_review_member_artwork UNIQUE (id_member, id_artwork)
) ENGINE=InnoDB;

-- =====================================================================
-- 4. TABLES DE JONCTION (resolution des relations N..N)
-- =====================================================================

CREATE TABLE artist_discipline (
    id_artist        INT NOT NULL,
    id_discipline    INT NOT NULL,
    PRIMARY KEY (id_artist, id_discipline),
    CONSTRAINT fk_ad_artist
        FOREIGN KEY (id_artist) REFERENCES artist(id_artist)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ad_discipline
        FOREIGN KEY (id_discipline) REFERENCES discipline(id_discipline)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE member_discipline (
    id_member        INT NOT NULL,
    id_discipline    INT NOT NULL,
    PRIMARY KEY (id_member, id_discipline),
    CONSTRAINT fk_md_member
        FOREIGN KEY (id_member) REFERENCES community_member(id_member)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_md_discipline
        FOREIGN KEY (id_discipline) REFERENCES discipline(id_discipline)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE artwork_has_tag (
    id_artwork       INT NOT NULL,
    id_tag           INT NOT NULL,
    PRIMARY KEY (id_artwork, id_tag),
    CONSTRAINT fk_aht_artwork
        FOREIGN KEY (id_artwork) REFERENCES artwork(id_artwork)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_aht_tag
        FOREIGN KEY (id_tag) REFERENCES artwork_tag(id_tag)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE TABLE exhibition_artwork (
    id_exhibition    INT NOT NULL,
    id_artwork       INT NOT NULL,
    PRIMARY KEY (id_exhibition, id_artwork),
    CONSTRAINT fk_ea_exhibition
        FOREIGN KEY (id_exhibition) REFERENCES exhibition(id_exhibition)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_ea_artwork
        FOREIGN KEY (id_artwork) REFERENCES artwork(id_artwork)
        ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;
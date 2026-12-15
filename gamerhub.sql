CREATE DATABASE IF NOT EXISTS gamerhub CHARACTER SET utf8mb4;
USE gamerhub;

CREATE TABLE IF NOT EXISTS accounts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(255),
    nickname VARCHAR(255),
    games VARCHAR(255),
    avatar VARCHAR(255),
    notifications BIT NOT NULL,
    administrator BIT NOT NULL DEFAULT b'0',
    enabled BIT NOT NULL DEFAULT b'1',
    company BIT NOT NULL DEFAULT b'0'
);

SET @add_administrator = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema = DATABASE() AND table_name = 'accounts' AND column_name = 'administrator'),
    'SELECT 1', 'ALTER TABLE accounts ADD COLUMN administrator BIT NOT NULL DEFAULT 0'
);
PREPARE account_access_statement FROM @add_administrator;
EXECUTE account_access_statement;
DEALLOCATE PREPARE account_access_statement;

SET @add_company = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema = DATABASE() AND table_name = 'accounts' AND column_name = 'company'),
    'SELECT 1', 'ALTER TABLE accounts ADD COLUMN company BIT NOT NULL DEFAULT 0'
);
PREPARE account_company_statement FROM @add_company;
EXECUTE account_company_statement;
DEALLOCATE PREPARE account_company_statement;

SET @add_enabled = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema = DATABASE() AND table_name = 'accounts' AND column_name = 'enabled'),
    'SELECT 1', 'ALTER TABLE accounts ADD COLUMN enabled BIT NOT NULL DEFAULT 1'
);
PREPARE account_access_statement FROM @add_enabled;
EXECUTE account_access_statement;
DEALLOCATE PREPARE account_access_statement;

CREATE TABLE IF NOT EXISTS gamer_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255),
    category VARCHAR(255),
    location VARCHAR(255),
    address VARCHAR(255),
    organizer VARCHAR(255),
    services VARCHAR(255),
    exhibitors VARCHAR(255),
    description VARCHAR(2000),
    date DATE,
    time VARCHAR(255),
    featured BIT NOT NULL,
    owner_id BIGINT,
    CONSTRAINT fk_event_owner FOREIGN KEY (owner_id) REFERENCES accounts(id)
);

SET @owner_column_sql = IF(
    (SELECT COUNT(*) FROM information_schema.columns
     WHERE table_schema = DATABASE() AND table_name = 'gamer_events' AND column_name = 'owner_id') = 0,
    'ALTER TABLE gamer_events ADD COLUMN owner_id BIGINT NULL, ADD CONSTRAINT fk_event_owner FOREIGN KEY (owner_id) REFERENCES accounts(id)',
    'SELECT 1'
);
PREPARE owner_column_statement FROM @owner_column_sql;
EXECUTE owner_column_statement;
DEALLOCATE PREPARE owner_column_statement;

CREATE TABLE IF NOT EXISTS sponsorships (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    account_id BIGINT NOT NULL,
    event_id BIGINT,
    brand VARCHAR(80) NOT NULL,
    message VARCHAR(240) NOT NULL,
    placement VARCHAR(10) NOT NULL,
    FOREIGN KEY (account_id) REFERENCES accounts(id),
    FOREIGN KEY (event_id) REFERENCES gamer_events(id)
);

CREATE TABLE IF NOT EXISTS event_media (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    caption VARCHAR(100) NOT NULL,
    content_type VARCHAR(30) NOT NULL,
    content LONGBLOB NOT NULL,
    FOREIGN KEY (event_id) REFERENCES gamer_events(id)
);

CREATE TABLE IF NOT EXISTS event_comments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    body VARCHAR(1000) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    approved BIT NOT NULL DEFAULT b'1',
    FOREIGN KEY (event_id) REFERENCES gamer_events(id),
    FOREIGN KEY (author_id) REFERENCES accounts(id)
);

SET @add_comment_approval = IF(
    EXISTS(SELECT 1 FROM information_schema.columns
           WHERE table_schema = DATABASE() AND table_name = 'event_comments' AND column_name = 'approved'),
    'SELECT 1', 'ALTER TABLE event_comments ADD COLUMN approved BIT NOT NULL DEFAULT 1'
);
PREPARE comment_approval_statement FROM @add_comment_approval;
EXECUTE comment_approval_statement;
DEALLOCATE PREPARE comment_approval_statement;

CREATE TABLE IF NOT EXISTS event_ratings (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    score INT NOT NULL,
    CONSTRAINT uq_event_rating UNIQUE (event_id, author_id),
    CONSTRAINT ck_rating_score CHECK (score BETWEEN 1 AND 5),
    FOREIGN KEY (event_id) REFERENCES gamer_events(id),
    FOREIGN KEY (author_id) REFERENCES accounts(id)
);

CREATE TABLE IF NOT EXISTS event_shares (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    event_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    channel VARCHAR(20) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT uq_event_share UNIQUE (event_id, author_id, channel),
    FOREIGN KEY (event_id) REFERENCES gamer_events(id),
    FOREIGN KEY (author_id) REFERENCES accounts(id)
);

INSERT INTO gamer_events
    (title, category, location, address, organizer, services, exhibitors, description, date, time, featured)
SELECT seed.title, seed.category, seed.location, seed.address, seed.organizer, seed.services,
       seed.exhibitors, seed.description, seed.date, seed.time, seed.featured
FROM (
    SELECT 'Nexo competitivo' AS title, 'Esports' AS category, 'Santiago' AS location,
           'Av. Demo 1200' AS address, 'Comunidad Nexo' AS organizer,
           'Estacionamiento: disponible. Transporte: metro cercano. Comida: food trucks. Alojamiento: no incluido.' AS services,
           'Equipos y relatores de la comunidad' AS exhibitors,
           'Torneo de League of Legends y Valorant, partidas abiertas y una final presencial.' AS description,
           CURRENT_DATE + INTERVAL 7 DAY AS date, '15:00' AS time, 1 AS featured
    UNION ALL
    SELECT 'Indie Play', 'Indie', 'Valparaíso', 'Calle Ejemplo 450', 'Colectivo Indie Play',
           'Estacionamiento: no disponible. Transporte: buses locales. Comida: cafetería. Alojamiento: no incluido.',
           'Estudios independientes invitados',
           'Prueba videojuegos independientes, conoce a sus creadores y participa en talleres.',
           CURRENT_DATE + INTERVAL 14 DAY, '11:00', 1
    UNION ALL
    SELECT 'Encuentro retro', 'Retro', 'Concepción', 'Pasaje Virtual 80', 'Club Retro',
           'Estacionamiento: limitado. Transporte: buses locales. Comida: puestos en el recinto. Alojamiento: no incluido.',
           'Coleccionistas y comunidades retro',
           'Una jornada de consolas clásicas, arcades y juegos de pelea para compartir en comunidad.',
           CURRENT_DATE + INTERVAL 21 DAY, '12:30', 0
) AS seed
LEFT JOIN gamer_events AS existing ON existing.title = seed.title
WHERE existing.id IS NULL;

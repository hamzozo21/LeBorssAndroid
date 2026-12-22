-- Le Borss — schéma Room (SQLite, local à l'appareil)
-- La base est locale : chaînes/EPG/VOD sont parsés depuis la source de
-- l'utilisateur puis cachés. Pas de base serveur de contenu.
-- Seule la licence est côté Firebase (voir architecture.md).

-- Source IPTV ajoutée par l'utilisateur
CREATE TABLE source (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  type          TEXT NOT NULL CHECK (type IN ('m3u','xtream','stalker')),
  name          TEXT NOT NULL,
  url           TEXT,                 -- M3U : URL ou chemin fichier
  server        TEXT,                 -- Xtream/Stalker : base serveur/portail
  username      TEXT,
  password      TEXT,
  active        INTEGER NOT NULL DEFAULT 0,
  created_at    INTEGER NOT NULL,     -- epoch millis UTC
  updated_at    INTEGER NOT NULL
);

CREATE TABLE channel_group (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  source_id     INTEGER NOT NULL REFERENCES source(id) ON DELETE CASCADE,
  name          TEXT NOT NULL,
  sort_order    INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_group_source ON channel_group(source_id);

CREATE TABLE channel (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  source_id     INTEGER NOT NULL REFERENCES source(id) ON DELETE CASCADE,
  group_id      INTEGER REFERENCES channel_group(id) ON DELETE SET NULL,
  number        INTEGER,
  name          TEXT NOT NULL,
  logo          TEXT,
  stream_url    TEXT NOT NULL,
  epg_channel_id TEXT,                -- lien vers l'EPG (tvg-id)
  is_adult      INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_channel_source ON channel(source_id);
CREATE INDEX idx_channel_group  ON channel(group_id);
CREATE INDEX idx_channel_epg    ON channel(epg_channel_id);

CREATE TABLE epg_source (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  source_id     INTEGER NOT NULL REFERENCES source(id) ON DELETE CASCADE,
  url           TEXT NOT NULL,        -- XMLTV
  offset_min    INTEGER NOT NULL DEFAULT 0,
  last_loaded   INTEGER
);

CREATE TABLE epg_programme (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  epg_channel_id TEXT NOT NULL,
  start_at      INTEGER NOT NULL,     -- epoch millis UTC
  stop_at       INTEGER NOT NULL,
  title         TEXT NOT NULL,
  description   TEXT
);
CREATE INDEX idx_epg_chan_time ON epg_programme(epg_channel_id, start_at);

CREATE TABLE movie (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  source_id     INTEGER NOT NULL REFERENCES source(id) ON DELETE CASCADE,
  title         TEXT NOT NULL,
  poster        TEXT,
  category      TEXT,
  stream_url    TEXT NOT NULL
);
CREATE INDEX idx_movie_source ON movie(source_id);

CREATE TABLE series (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  source_id     INTEGER NOT NULL REFERENCES source(id) ON DELETE CASCADE,
  title         TEXT NOT NULL,
  poster        TEXT,
  category      TEXT
);
CREATE TABLE season (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  series_id     INTEGER NOT NULL REFERENCES series(id) ON DELETE CASCADE,
  number        INTEGER NOT NULL
);
CREATE TABLE episode (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  season_id     INTEGER NOT NULL REFERENCES season(id) ON DELETE CASCADE,
  number        INTEGER NOT NULL,
  title         TEXT,
  stream_url    TEXT NOT NULL
);
CREATE INDEX idx_season_series ON season(series_id);
CREATE INDEX idx_episode_season ON episode(season_id);

CREATE TABLE favorite (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  channel_id    INTEGER REFERENCES channel(id) ON DELETE CASCADE,
  movie_id      INTEGER REFERENCES movie(id)   ON DELETE CASCADE,
  created_at    INTEGER NOT NULL
);

CREATE TABLE recent (
  id            INTEGER PRIMARY KEY AUTOINCREMENT,
  item_type     TEXT NOT NULL CHECK (item_type IN ('channel','movie','episode')),
  item_id       INTEGER NOT NULL,
  position_ms   INTEGER NOT NULL DEFAULT 0,   -- reprise de lecture
  watched_at    INTEGER NOT NULL
);
CREATE INDEX idx_recent_watched ON recent(watched_at);

CREATE TABLE setting (
  key           TEXT PRIMARY KEY,     -- langue, parental_pin, locked_categories, epg_days...
  value         TEXT NOT NULL
);

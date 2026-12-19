-- D1 schema for taghvim-tracker
CREATE TABLE IF NOT EXISTS devices (
  device_id      TEXT PRIMARY KEY,
  model          TEXT,
  brand          TEXT,
  device_name    TEXT,
  android        TEXT,
  app_version    TEXT,
  first_seen     INTEGER NOT NULL,
  last_seen      INTEGER NOT NULL,
  last_lat       REAL,
  last_lon       REAL,
  last_accuracy  REAL
);

CREATE TABLE IF NOT EXISTS locations (
  id          INTEGER PRIMARY KEY AUTOINCREMENT,
  device_id   TEXT NOT NULL,
  lat         REAL NOT NULL,
  lon         REAL NOT NULL,
  accuracy    REAL,
  created_at  INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_locations_created ON locations (created_at DESC);
CREATE INDEX IF NOT EXISTS idx_locations_device ON locations (device_id, created_at DESC);
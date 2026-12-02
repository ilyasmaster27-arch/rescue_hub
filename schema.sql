PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS reports (
    id INTEGER PRIMARY KEY,
    kind TEXT NOT NULL CHECK (kind IN ('LOST', 'FOUND')),
    species TEXT NOT NULL CHECK (species IN ('DOG', 'CAT', 'OTHER')),
    size TEXT NOT NULL CHECK (size IN ('SMALL', 'MEDIUM', 'LARGE')),
    color TEXT NOT NULL CHECK (color IN ('BLACK', 'WHITE', 'GRAY', 'BROWN', 'MIXED', 'OTHER')),
    district TEXT NOT NULL CHECK (district IN ('CENTRAL', 'NORTH', 'SOUTH', 'EAST', 'WEST')),
    event_date TEXT NOT NULL CHECK (length(event_date) = 10 AND date(event_date, '+0 days') IS event_date),
    description TEXT NOT NULL CHECK (length(trim(description)) BETWEEN 10 AND 500),
    contact TEXT NOT NULL CHECK (length(trim(contact)) BETWEEN 3 AND 80),
    status TEXT NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED', 'ARCHIVED')),
    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

CREATE TABLE IF NOT EXISTS report_photos (
    report_id INTEGER PRIMARY KEY REFERENCES reports(id) ON DELETE CASCADE,
    image BLOB NOT NULL CHECK (typeof(image) = 'blob' AND length(image) > 0)
);

CREATE TABLE IF NOT EXISTS matches (
    id INTEGER PRIMARY KEY,
    lost_id INTEGER NOT NULL REFERENCES reports(id),
    found_id INTEGER NOT NULL REFERENCES reports(id),
    score INTEGER NOT NULL CHECK (typeof(score) = 'integer' AND score BETWEEN 0 AND 100),
    status TEXT NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING', 'REJECTED', 'CONFIRMED')),
    created_at TEXT NOT NULL DEFAULT (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
    decided_at TEXT,
    CHECK (lost_id <> found_id),
    CHECK ((status = 'PENDING' AND decided_at IS NULL) OR (status <> 'PENDING' AND decided_at IS NOT NULL)),
    UNIQUE (lost_id, found_id)
);

CREATE INDEX IF NOT EXISTS reports_candidates ON reports (status, kind, species, event_date);
CREATE INDEX IF NOT EXISTS matches_pending_lost ON matches (status, lost_id);
CREATE INDEX IF NOT EXISTS matches_pending_found ON matches (status, found_id);

-- University Network System — schema v1 (SQLite)
PRAGMA journal_mode = WAL;

CREATE TABLE IF NOT EXISTS users (
    id                  TEXT PRIMARY KEY,
    full_name           TEXT NOT NULL,
    username            TEXT NOT NULL UNIQUE,
    password_hash       TEXT NOT NULL,
    role                TEXT NOT NULL CHECK (role IN ('STUDENT','ADMIN')),
    registration_number TEXT,             -- so STUDENT
    department          TEXT              -- so ADMIN
);

CREATE TABLE IF NOT EXISTS laboratories (
    id      TEXT PRIMARY KEY,
    name    TEXT NOT NULL,
    building TEXT NOT NULL,
    room    TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS computers (
    id      TEXT PRIMARY KEY,
    lab_id  TEXT NOT NULL REFERENCES laboratories(id) ON DELETE CASCADE,
    tag     TEXT NOT NULL,
    status  TEXT NOT NULL CHECK (status IN ('AVAILABLE','IN_USE','MAINTENANCE')),
    UNIQUE (lab_id, tag)
);

CREATE TABLE IF NOT EXISTS reservations (
    id          TEXT PRIMARY KEY,
    student_id  TEXT NOT NULL REFERENCES users(id),
    computer_id TEXT NOT NULL REFERENCES computers(id),
    start_time  TEXT NOT NULL,            -- ISO-8601: 2026-11-14T15:00
    end_time    TEXT NOT NULL,
    status      TEXT NOT NULL CHECK (status IN ('ACTIVE','CANCELLED','COMPLETED'))
);
CREATE INDEX IF NOT EXISTS idx_reservations_computer_status
    ON reservations (computer_id, status);
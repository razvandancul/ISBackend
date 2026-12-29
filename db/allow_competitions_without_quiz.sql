-- PostgreSQL. Run once on an existing database.
-- A fresh database gets the schema directly from Hibernate.
BEGIN;

-- A file task competition has no quiz.
ALTER TABLE IF EXISTS competition_entity
    ALTER COLUMN quiz_id DROP NOT NULL;

-- Only needed if the backend already created this table with a 255 character limit.
ALTER TABLE IF EXISTS task_entity
    ALTER COLUMN description TYPE text;

COMMIT;

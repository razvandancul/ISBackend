-- PostgreSQL. Run once before starting the updated backend on an existing database.
-- A fresh database gets the schema directly from Hibernate.
BEGIN;

ALTER TABLE IF EXISTS competition_participant_entity
    ADD COLUMN IF NOT EXISTS joined_at timestamp;

DO $$
BEGIN
    IF to_regclass('competition_participant_entity') IS NULL THEN
        RETURN;
    END IF;

    -- Earlier versions did not record join times. Keep old rows ordered by id.
    UPDATE competition_participant_entity SET joined_at = LOCALTIMESTAMP WHERE joined_at IS NULL;
    ALTER TABLE competition_participant_entity ALTER COLUMN joined_at SET NOT NULL;

    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint
        WHERE conrelid = 'competition_participant_entity'::regclass
          AND conname = 'uk_competition_participant'
    ) THEN
        ALTER TABLE competition_participant_entity
            ADD CONSTRAINT uk_competition_participant UNIQUE (competition_id, user_id);
    END IF;

    IF EXISTS (
        SELECT 1 FROM pg_attribute
        WHERE attrelid = 'competition_participant_entity'::regclass
          AND attname = 'quiz_id' AND NOT attisdropped
    ) THEN
        IF EXISTS (
            SELECT 1 FROM competition_participant_entity p
            JOIN competition_entity c ON c.id = p.competition_id
            WHERE p.quiz_id IS DISTINCT FROM c.quiz_id
        ) THEN
            RAISE EXCEPTION 'A participant quiz differs from the competition quiz. Check the data before migrating.';
        END IF;
        ALTER TABLE competition_participant_entity DROP COLUMN quiz_id;
    END IF;
END $$;

COMMIT;

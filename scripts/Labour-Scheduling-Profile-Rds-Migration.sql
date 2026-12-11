-- Apply to the store database before deploying the scheduling-profile API source.
BEGIN;

ALTER TABLE labour_employees
    ADD COLUMN IF NOT EXISTS weekly_availability TEXT NOT NULL DEFAULT '???????',
    ADD COLUMN IF NOT EXISTS evening_start TEXT NOT NULL DEFAULT '16:00',
    ADD COLUMN IF NOT EXISTS can_open INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS can_close INTEGER NOT NULL DEFAULT 0;

UPDATE schema_version SET version = GREATEST(version, 27);
COMMIT;

SELECT version AS schema_version FROM schema_version;
SELECT column_name, data_type, column_default
FROM information_schema.columns
WHERE table_name = 'labour_employees'
  AND column_name IN ('weekly_availability', 'evening_start', 'can_open', 'can_close')
ORDER BY column_name;

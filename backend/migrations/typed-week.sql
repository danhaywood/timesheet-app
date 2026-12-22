-- Offline H2 upgrade for existing EclipseLink databases (DATABASE_TO_UPPER=false).
ALTER TABLE PROJECT ADD COLUMN IF NOT EXISTS project_description VARCHAR(2000);
-- Leave the old column readable by the previous binary during rollback.
ALTER TABLE ACTIVITY ALTER COLUMN IF EXISTS ARCHIVED SET DEFAULT FALSE;

-- Existing rows require verified offline mapping before startup (backend README).
ALTER TABLE TIMESHEETOWNER ADD COLUMN IF NOT EXISTS records_times BOOLEAN;
ALTER TABLE ACTIVITY ADD COLUMN IF NOT EXISTS creation_origin VARCHAR(16);
SELECT 1 / CASE WHEN EXISTS (SELECT 1 FROM TIMESHEETOWNER WHERE records_times IS NULL)
    OR EXISTS (SELECT 1 FROM ACTIVITY a JOIN WORKINGDAY d ON d.ID = a.DAY_ID
               JOIN TIMESHEETOWNER o ON o.ID = d.owner_id
               WHERE a.creation_origin IS NULL OR a.creation_origin NOT IN ('ANDROID','WEB','IMPORT')
                  OR o.records_times <> (a.STARTTIME IS NOT NULL))
    THEN 0 ELSE 1 END;
ALTER TABLE TIMESHEETOWNER ALTER COLUMN records_times SET NOT NULL;
ALTER TABLE ACTIVITY ALTER COLUMN creation_origin SET NOT NULL;

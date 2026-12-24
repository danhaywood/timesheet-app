ALTER TABLE TIMESHEETOWNER ADD COLUMN activity_writes BOOLEAN DEFAULT FALSE NOT NULL;

CREATE TABLE activity_receipt (
    dataset_id VARCHAR(36) NOT NULL,
    owner_id VARCHAR(36) NOT NULL,
    operation_id VARCHAR(36) NOT NULL,
    command_body TEXT NOT NULL,
    result_body TEXT NOT NULL,
    PRIMARY KEY (dataset_id, owner_id, operation_id)
);

CREATE TABLE activity_cursor (
    token VARCHAR(36) PRIMARY KEY,
    owner_uuid VARCHAR(36) NOT NULL,
    dataset_id VARCHAR(36) NOT NULL,
    restore_id VARCHAR(36) NOT NULL,
    after_pos BIGINT NOT NULL,
    upper_pos BIGINT,
    expires_at BIGINT NOT NULL
);

-- Allocate under a transaction lock so readers never skip an uncommitted position.
CREATE TABLE activity_clock (owner_key BIGINT PRIMARY KEY, last_pos BIGINT NOT NULL);
CREATE TABLE activity_day (
    owner_key BIGINT NOT NULL,
    pos BIGINT NOT NULL,
    day_key BIGINT NOT NULL,
    day_date DATE NOT NULL,
    revision BIGINT NOT NULL,
    removed VARCHAR(36) UNIQUE,
    PRIMARY KEY (owner_key, pos)
);
CREATE INDEX activity_date ON activity_day(owner_key, day_date, pos);

CREATE TABLE activity_entry (
    owner_key BIGINT NOT NULL,
    pos BIGINT NOT NULL,
    entry_uuid VARCHAR(36) NOT NULL,
    entry_version BIGINT NOT NULL,
    source_kind VARCHAR(16) NOT NULL,
    project_code VARCHAR(100) NOT NULL,
    project_uuid VARCHAR(36) NOT NULL,
    start_time TIME,
    seconds_count BIGINT NOT NULL,
    memo TEXT,
    numbers TEXT NOT NULL,
    PRIMARY KEY (owner_key, pos, entry_uuid)
);
CREATE TABLE activity_link (
    owner_key BIGINT NOT NULL,
    pos BIGINT NOT NULL,
    ticket_no VARCHAR(255) NOT NULL,
    ticket_uuid VARCHAR(36) NOT NULL,
    PRIMARY KEY (owner_key, pos, ticket_no)
);

CREATE VIEW activity_entry_source AS
SELECT h.owner_key, h.pos, a.UUID AS entry_uuid, a.VERSION AS entry_version,
       a.creation_origin AS source_kind, p.CODE AS project_code, p.UUID AS project_uuid,
       a.STARTTIME AS start_time, a.DURATIONSECONDS AS seconds_count, a.NOTES AS memo,
       a.TICKETNUMBERS AS numbers
FROM activity_day h JOIN ACTIVITY a ON a.DAY_ID=h.day_key JOIN PROJECT p ON p.ID=a.PROJECT_ID;

CREATE VIEW activity_link_source AS
SELECT DISTINCT a.owner_key, a.pos, t.ticket_number AS ticket_no, t.UUID AS ticket_uuid
FROM activity_entry a JOIN TICKET t ON POSITION(',' || t.ticket_number || ',' IN ',' || a.numbers || ',') > 0;

INSERT INTO activity_day
SELECT owner_id, ROW_NUMBER() OVER (PARTITION BY owner_id ORDER BY work_date), ID, work_date, VERSION, NULL
FROM WORKINGDAY;
INSERT INTO activity_clock SELECT owner_key, MAX(pos) FROM activity_day GROUP BY owner_key;
INSERT INTO activity_entry SELECT * FROM activity_entry_source;
INSERT INTO activity_link SELECT * FROM activity_link_source;

CREATE FUNCTION journal_booking() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    day_id_value BIGINT;
    who BIGINT;
    tick BIGINT;
    deleted_id VARCHAR(36);
BEGIN
    IF TG_TABLE_NAME = 'workingday' THEN
        day_id_value := NEW.ID;
    ELSIF TG_OP = 'DELETE' THEN
        day_id_value := OLD.DAY_ID;
        deleted_id := OLD.UUID;
    ELSE
        day_id_value := NEW.DAY_ID;
    END IF;
    SELECT owner_id INTO STRICT who FROM WORKINGDAY WHERE ID=day_id_value;
    INSERT INTO activity_clock VALUES (who,1)
        ON CONFLICT (owner_key) DO UPDATE SET last_pos=activity_clock.last_pos+1
        RETURNING last_pos INTO tick;
    INSERT INTO activity_day SELECT who,tick,ID,work_date,VERSION,deleted_id FROM WORKINGDAY WHERE ID=day_id_value;
    INSERT INTO activity_entry SELECT * FROM activity_entry_source WHERE owner_key=who AND pos=tick;
    INSERT INTO activity_link SELECT * FROM activity_link_source WHERE owner_key=who AND pos=tick;
    RETURN NULL;
END;
$$;
CREATE TRIGGER journal_day AFTER INSERT OR UPDATE ON WORKINGDAY FOR EACH ROW EXECUTE FUNCTION journal_booking();
CREATE TRIGGER journal_entry AFTER INSERT OR UPDATE OR DELETE ON ACTIVITY FOR EACH ROW EXECUTE FUNCTION journal_booking();

-- EclipseLink may insert a new ticket after the activity that references its number.
CREATE FUNCTION journal_ticket() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO activity_link SELECT * FROM activity_link_source WHERE ticket_no=NEW.ticket_number
        ON CONFLICT DO NOTHING;
    RETURN NULL;
END;
$$;
CREATE TRIGGER journal_ticket AFTER INSERT ON TICKET FOR EACH ROW EXECUTE FUNCTION journal_ticket();

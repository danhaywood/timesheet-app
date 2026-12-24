ALTER TABLE TIMESHEETOWNER ADD COLUMN catalogue_writes BOOLEAN DEFAULT FALSE NOT NULL;

CREATE TABLE catalogue_identity (
    singleton INTEGER PRIMARY KEY CHECK (singleton = 1),
    dataset_id VARCHAR(36) NOT NULL,
    restore_id VARCHAR(36) NOT NULL
);
INSERT INTO catalogue_identity VALUES (1, gen_random_uuid()::text, gen_random_uuid()::text);

CREATE TABLE catalogue_deletion (
    ordinal_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    kind VARCHAR(10) NOT NULL,
    business_key VARCHAR(255) NOT NULL,
    generation VARCHAR(36) NOT NULL UNIQUE,
    parent_code VARCHAR(100)
);

CREATE TABLE catalogue_receipt (
    dataset_id VARCHAR(36) NOT NULL,
    owner_id VARCHAR(36) NOT NULL,
    operation_id VARCHAR(36) NOT NULL,
    command_body TEXT NOT NULL,
    result_body TEXT NOT NULL,
    PRIMARY KEY (dataset_id, owner_id, operation_id)
);

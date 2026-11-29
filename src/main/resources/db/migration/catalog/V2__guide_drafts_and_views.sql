ALTER TABLE catalog.machines ADD COLUMN retired_at timestamptz, ADD COLUMN draft_generated_at timestamptz;
CREATE TABLE catalog.machine_draft_steps (
    machine_id uuid NOT NULL REFERENCES catalog.machines(id), position integer NOT NULL, text varchar(1000) NOT NULL,
    PRIMARY KEY (machine_id, position)
);
CREATE TABLE catalog.machine_draft_mistakes (
    machine_id uuid NOT NULL REFERENCES catalog.machines(id), position integer NOT NULL, text varchar(1000) NOT NULL,
    PRIMARY KEY (machine_id, position)
);
CREATE TABLE catalog.guide_views (
    id uuid PRIMARY KEY, machine_id uuid NOT NULL REFERENCES catalog.machines(id), client_id uuid NOT NULL, viewed_at timestamptz NOT NULL
);
CREATE INDEX guide_views_client_period ON catalog.guide_views(client_id, viewed_at, machine_id);

CREATE TABLE catalog.machines (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    muscle_group VARCHAR(60) NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('IN_REVIEW', 'PUBLISHED', 'RETIRED')),
    animation_reference VARCHAR(255) NOT NULL,
    animation_seconds INTEGER NOT NULL CHECK (animation_seconds > 0),
    reviewed_by VARCHAR(64), reviewed_at TIMESTAMPTZ,
    CHECK (status <> 'PUBLISHED' OR (reviewed_by IS NOT NULL AND reviewed_at IS NOT NULL))
);
CREATE UNIQUE INDEX machines_name_unique ON catalog.machines (LOWER(name));
CREATE TABLE catalog.machine_reference_photos (
    machine_id UUID NOT NULL REFERENCES catalog.machines(id) ON DELETE CASCADE,
    position INTEGER NOT NULL, media_reference VARCHAR(255) NOT NULL,
    PRIMARY KEY (machine_id, position)
);
CREATE TABLE catalog.machine_key_steps (
    machine_id UUID NOT NULL REFERENCES catalog.machines(id) ON DELETE CASCADE,
    step_order INTEGER NOT NULL, position INTEGER NOT NULL, text VARCHAR(1000) NOT NULL,
    requires_supervision BOOLEAN NOT NULL, PRIMARY KEY (machine_id, step_order)
);
CREATE TABLE catalog.machine_common_mistakes (
    machine_id UUID NOT NULL REFERENCES catalog.machines(id) ON DELETE CASCADE,
    position INTEGER NOT NULL, text VARCHAR(1000) NOT NULL, PRIMARY KEY (machine_id, position)
);

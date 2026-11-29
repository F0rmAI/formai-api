CREATE TABLE recognition.recognition_models (
    id UUID PRIMARY KEY, threshold NUMERIC(10,9) NOT NULL CHECK (threshold > 0 AND threshold <= 1)
);
INSERT INTO recognition.recognition_models(id, threshold) VALUES ('00000000-0000-0000-0000-000000000001', 0.70);
CREATE TABLE recognition.model_versions (
    model_id UUID NOT NULL REFERENCES recognition.recognition_models(id) ON DELETE CASCADE,
    position INTEGER NOT NULL, version_number INTEGER NOT NULL CHECK (version_number > 0),
    status VARCHAR(20) NOT NULL CHECK (status IN ('CANDIDATE', 'ACTIVE', 'RETIRED')),
    top_one_accuracy NUMERIC(6,3) NOT NULL, top_three_accuracy NUMERIC(6,3) NOT NULL,
    trained_at TIMESTAMPTZ NOT NULL,
    CHECK (top_one_accuracy >= 0 AND top_three_accuracy >= top_one_accuracy AND top_three_accuracy <= 100),
    PRIMARY KEY (model_id, position), UNIQUE (model_id, version_number)
);
CREATE TABLE recognition.recognizable_machines (
    id UUID PRIMARY KEY, name VARCHAR(120) NOT NULL, muscle_group VARCHAR(60) NOT NULL, available BOOLEAN NOT NULL
);
CREATE TABLE recognition.recognition_attempts (
    id UUID PRIMARY KEY, client_id UUID NOT NULL, photo_reference VARCHAR(255), photo_reuse_authorized BOOLEAN NOT NULL,
    result VARCHAR(24) NOT NULL CHECK (result IN ('RECOGNIZED', 'UNCERTAIN', 'FAILED', 'MANUALLY_SELECTED')),
    chosen_machine_id UUID, model_version INTEGER NOT NULL, feedback_correct BOOLEAN, corrected_machine_id UUID,
    feedback_at TIMESTAMPTZ, attempted_at TIMESTAMPTZ NOT NULL,
    CHECK (photo_reference IS NULL OR photo_reuse_authorized)
);
CREATE INDEX recognition_attempts_owner ON recognition.recognition_attempts(client_id, attempted_at DESC);
CREATE TABLE recognition.attempt_predictions (
    attempt_id UUID NOT NULL REFERENCES recognition.recognition_attempts(id) ON DELETE CASCADE,
    position INTEGER NOT NULL, machine_id UUID NOT NULL, confidence NUMERIC(10,9) NOT NULL CHECK (confidence >= 0 AND confidence <= 1),
    PRIMARY KEY (attempt_id, position)
);

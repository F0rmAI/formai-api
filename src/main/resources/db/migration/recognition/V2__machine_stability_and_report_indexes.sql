ALTER TABLE recognition.recognizable_machines ADD COLUMN stability varchar(20) NOT NULL DEFAULT 'STABLE'
    CHECK (stability IN ('STABLE', 'UNSTABLE'));
CREATE INDEX recognition_attempts_client_period ON recognition.recognition_attempts(client_id, attempted_at);
CREATE INDEX recognition_attempts_period ON recognition.recognition_attempts(attempted_at);

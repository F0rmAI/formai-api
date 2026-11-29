-- A missing per-client load means free load; recorded set loads remain required.
ALTER TABLE tracking.workout_session_exercises ALTER COLUMN target_load_kg DROP NOT NULL;

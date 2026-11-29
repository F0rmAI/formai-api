-- Template prescriptions live in routine_versions.sessions_json, not individual SQL columns.
-- Their load and the assignment rest override are removed by the JSON mappers, with no data rewrite.
-- Databases are recreated for this contract; there is no legacy JSON conversion.
ALTER TABLE planning.client_plan_assignments RENAME COLUMN adjustments_json TO loads_json;

DELETE FROM planning.exercises WHERE holder_id IS NULL;

INSERT INTO planning.exercises (id, holder_id, name, muscle_group, equipment, status) VALUES
    ('a1b2c3d4-0000-4000-8000-000000000101', NULL, 'Press de pecho en máquina', 'Pecho', 'Máquina de press de pecho', 'ACTIVE'),
    ('a1b2c3d4-0000-4000-8000-000000000103', NULL, 'Press de banca con barra', 'Pecho', 'Barra y banco plano', 'ACTIVE'),
    ('a1b2c3d4-0000-4000-8000-000000000104', NULL, 'Jalón al pecho', 'Espalda', 'Polea alta', 'ACTIVE'),
    ('a1b2c3d4-0000-4000-8000-000000000106', NULL, 'Remo con mancuerna a una mano', 'Espalda', 'Mancuerna y banco', 'ACTIVE'),
    ('a1b2c3d4-0000-4000-8000-000000000107', NULL, 'Prensa de pierna 45°', 'Piernas', 'Máquina de prensa 45°', 'ACTIVE'),
    ('a1b2c3d4-0000-4000-8000-000000000108', NULL, 'Extensión de cuádriceps', 'Piernas', 'Máquina de extensión', 'ACTIVE'),
    ('a1b2c3d4-0000-4000-8000-000000000110', NULL, 'Elevación de talones sentado', 'Piernas', 'Máquina de pantorrilla', 'ACTIVE');

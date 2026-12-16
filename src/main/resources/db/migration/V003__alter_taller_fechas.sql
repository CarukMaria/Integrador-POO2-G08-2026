ALTER TABLE taller RENAME COLUMN fecha TO fecha_inicio;

ALTER TABLE taller ADD COLUMN fecha_limite_inscripcion DATE;

ALTER TABLE taller ADD COLUMN fecha_alta DATE;

UPDATE taller
SET fecha_limite_inscripcion = fecha_inicio,
    fecha_alta = DATEADD('DAY', -1, fecha_inicio)
WHERE fecha_limite_inscripcion IS NULL OR fecha_alta IS NULL;

ALTER TABLE taller ALTER COLUMN fecha_limite_inscripcion SET NOT NULL;

ALTER TABLE taller ALTER COLUMN fecha_alta SET NOT NULL;

ALTER TABLE taller ADD CONSTRAINT ck_taller_fechas
    CHECK (fecha_alta < fecha_limite_inscripcion AND fecha_limite_inscripcion <= fecha_inicio);

CREATE SEQUENCE inscripcion_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE inscripcion (
    id BIGINT DEFAULT NEXT VALUE FOR inscripcion_seq NOT NULL,
    taller_id BIGINT NOT NULL,
    nombre VARCHAR(100) NOT NULL,
    documento VARCHAR(9) NOT NULL,
    estado VARCHAR(20) NOT NULL,
    CONSTRAINT pk_inscripcion PRIMARY KEY (id),
    CONSTRAINT fk_inscripcion_taller FOREIGN KEY (taller_id) REFERENCES taller (id),
    CONSTRAINT ck_inscripcion_estado CHECK (estado IN ('VIGENTE', 'CANCELADA'))
);

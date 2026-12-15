ALTER TABLE contacto ADD COLUMN usuario_id BIGINT;
ALTER TABLE contacto ADD COLUMN fecha_actividad DATETIME(6) DEFAULT CURRENT_TIMESTAMP(6) NOT NULL;
UPDATE contacto SET fecha_actividad = fecha_creacion;

CREATE INDEX idx_contacto_usuario ON contacto (usuario_id);

CREATE TABLE contacto_mensaje (
    id BIGINT NOT NULL AUTO_INCREMENT,
    contacto_id BIGINT NOT NULL,
    autor VARCHAR(20) NOT NULL,
    texto TEXT NOT NULL,
    fecha_envio DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_contacto_mensaje_contacto FOREIGN KEY (contacto_id) REFERENCES contacto(id) ON DELETE CASCADE
);

INSERT INTO contacto_mensaje (contacto_id, autor, texto)
SELECT id, 'ADMINISTRADOR', respuesta
FROM contacto
WHERE respuesta IS NOT NULL AND TRIM(respuesta) <> '';

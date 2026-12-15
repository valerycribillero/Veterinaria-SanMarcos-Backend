CREATE TABLE IF NOT EXISTS servicios_catalogo (
    codigo VARCHAR(10) NOT NULL,
    categoria VARCHAR(50) NOT NULL,
    nombre_servicio VARCHAR(120) NOT NULL,
    especie VARCHAR(50) NOT NULL,
    duracion_aprox VARCHAR(25) NOT NULL,
    precio_clp INT NOT NULL,
    observaciones VARCHAR(255),
    activo BIT NOT NULL,
    PRIMARY KEY (codigo)
);

CREATE TABLE IF NOT EXISTS solicitudes_servicio (
    id BIGINT NOT NULL AUTO_INCREMENT,
    servicio_codigo VARCHAR(10) NOT NULL,
    dueno_id BIGINT NOT NULL,
    nombre_dueno VARCHAR(120) NOT NULL,
    telefono_dueno VARCHAR(20),
    paciente_id BIGINT NOT NULL,
    nombre_paciente VARCHAR(80) NOT NULL,
    especie_paciente VARCHAR(40) NOT NULL,
    motivo TEXT NOT NULL,
    fecha_hora_solicitada DATETIME(6) NOT NULL,
    fecha_hora_propuesta DATETIME(6),
    veterinario_asignado_id BIGINT,
    nombre_veterinario_asignado VARCHAR(120),
    estado ENUM('PENDIENTE', 'CONFIRMADA', 'REAGENDAMIENTO_PROPUESTO', 'RECHAZADA', 'COMPLETADA') NOT NULL,
    observacion_recepcion TEXT,
    precio_referencial_clp INT NOT NULL,
    fecha_creacion DATETIME(6),
    fecha_actualizacion DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT fk_solicitud_servicio_catalogo FOREIGN KEY (servicio_codigo) REFERENCES servicios_catalogo(codigo)
);

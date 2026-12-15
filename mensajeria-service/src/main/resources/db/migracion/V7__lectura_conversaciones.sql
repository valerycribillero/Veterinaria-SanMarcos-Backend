ALTER TABLE contacto ADD COLUMN leido_admin_hasta BIGINT;
ALTER TABLE contacto ADD COLUMN leido_cliente_hasta BIGINT NOT NULL DEFAULT 0;

UPDATE contacto
SET leido_admin_hasta = COALESCE((
    SELECT MAX(m.id)
    FROM contacto_mensaje m
    WHERE m.contacto_id = contacto.id AND m.autor = 'CLIENTE'
), 0)
WHERE estado <> 'PENDIENTE';

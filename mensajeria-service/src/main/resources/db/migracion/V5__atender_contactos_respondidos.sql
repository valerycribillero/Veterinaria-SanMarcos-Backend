UPDATE contacto SET estado = 'ATENDIDO'
WHERE estado = 'PENDIENTE' AND respuesta IS NOT NULL AND TRIM(respuesta) <> '';

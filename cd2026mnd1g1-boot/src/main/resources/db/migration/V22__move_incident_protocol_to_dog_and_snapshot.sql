ALTER TABLE perro
    ADD COLUMN preferencia_incidencia_leve VARCHAR(20) DEFAULT 'NOTIFICACION' NOT NULL;

ALTER TABLE perro
    ADD COLUMN preferencia_incidencia_moderada VARCHAR(20) DEFAULT 'NOTIFICACION' NOT NULL;

ALTER TABLE perro
    ADD COLUMN preferencia_incidencia_grave VARCHAR(20) DEFAULT 'NOTIFICACION' NOT NULL;

ALTER TABLE perro
    ADD CONSTRAINT ck_perro_preferencia_incidencia_leve
        CHECK (preferencia_incidencia_leve IN ('NOTIFICACION', 'NADA', 'LLAMADA'));

ALTER TABLE perro
    ADD CONSTRAINT ck_perro_preferencia_incidencia_moderada
        CHECK (preferencia_incidencia_moderada IN ('NOTIFICACION', 'NADA', 'LLAMADA'));

ALTER TABLE perro
    ADD CONSTRAINT ck_perro_preferencia_incidencia_grave
        CHECK (preferencia_incidencia_grave IN ('NOTIFICACION', 'NADA', 'LLAMADA'));

UPDATE perro
SET preferencia_incidencia_leve = (
        SELECT tutor.preferencia_incidencia_leve
        FROM tutor
        WHERE tutor.id = perro.tutor_id
    ),
    preferencia_incidencia_moderada = (
        SELECT tutor.preferencia_incidencia_moderada
        FROM tutor
        WHERE tutor.id = perro.tutor_id
    ),
    preferencia_incidencia_grave = (
        SELECT tutor.preferencia_incidencia_grave
        FROM tutor
        WHERE tutor.id = perro.tutor_id
    )
WHERE perro.tutor_id IS NOT NULL;

ALTER TABLE incidencia
    ADD COLUMN preferencia_notificacion VARCHAR(20) DEFAULT 'NOTIFICACION' NOT NULL;

ALTER TABLE incidencia
    ADD CONSTRAINT ck_incidencia_preferencia_notificacion
        CHECK (preferencia_notificacion IN ('NOTIFICACION', 'NADA', 'LLAMADA'));

UPDATE incidencia
SET preferencia_notificacion = CASE incidencia.gravedad
    WHEN 'LEVE' THEN (
        SELECT perro.preferencia_incidencia_leve
        FROM perro
        JOIN reserva ON reserva.perro_id = perro.id
        WHERE reserva.id = incidencia.reserva_id
    )
    WHEN 'MODERADA' THEN (
        SELECT perro.preferencia_incidencia_moderada
        FROM perro
        JOIN reserva ON reserva.perro_id = perro.id
        WHERE reserva.id = incidencia.reserva_id
    )
    WHEN 'GRAVE' THEN (
        SELECT perro.preferencia_incidencia_grave
        FROM perro
        JOIN reserva ON reserva.perro_id = perro.id
        WHERE reserva.id = incidencia.reserva_id
    )
    ELSE 'NOTIFICACION'
END
WHERE incidencia.reserva_id IS NOT NULL;

UPDATE incidencia
SET preferencia_notificacion = CASE incidencia.gravedad
    WHEN 'LEVE' THEN (
        SELECT perro.preferencia_incidencia_leve
        FROM perro
        JOIN cita_peluqueria ON cita_peluqueria.perro_id = perro.id
        WHERE cita_peluqueria.id = incidencia.cita_id
    )
    WHEN 'MODERADA' THEN (
        SELECT perro.preferencia_incidencia_moderada
        FROM perro
        JOIN cita_peluqueria ON cita_peluqueria.perro_id = perro.id
        WHERE cita_peluqueria.id = incidencia.cita_id
    )
    WHEN 'GRAVE' THEN (
        SELECT perro.preferencia_incidencia_grave
        FROM perro
        JOIN cita_peluqueria ON cita_peluqueria.perro_id = perro.id
        WHERE cita_peluqueria.id = incidencia.cita_id
    )
    ELSE 'NOTIFICACION'
END
WHERE incidencia.reserva_id IS NULL
  AND incidencia.cita_id IS NOT NULL;

ALTER TABLE tutor DROP COLUMN preferencia_incidencia_leve;
ALTER TABLE tutor DROP COLUMN preferencia_incidencia_moderada;
ALTER TABLE tutor DROP COLUMN preferencia_incidencia_grave;

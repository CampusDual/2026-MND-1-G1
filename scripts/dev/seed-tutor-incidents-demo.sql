-- Incidencias ficticias para el portal de notificaciones del tutor.
-- Ejecutar solo en HSQLDB local después de los fixtures de recepción,
-- tutor, resúmenes diarios y cuidador. No borrar ni sobrescribir datos.

CREATE TABLE IF NOT EXISTS dev_fixture_registry (
    fixture_key VARCHAR(120) PRIMARY KEY,
    entity_id BIGINT NOT NULL
);

INSERT INTO incidencia (
    reserva_id, usuario_id, gravedad, descripcion, fecha_hora, preferencia_notificacion
)
SELECT reservation.entity_id, caregiver.id, 'LEVE',
       'E22 Demo: incidencia leve ya leída.',
       CURRENT_TIMESTAMP, dog.preferencia_incidencia_leve
FROM dev_fixture_registry reservation
JOIN reserva ON reserva.id = reservation.entity_id
JOIN perro dog ON dog.id = reserva.perro_id
JOIN usuarios caregiver ON caregiver.username = 'cuidador-a'
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-seen'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-mild'
  )
  AND NOT EXISTS (
      SELECT 1 FROM incidencia
      WHERE reserva_id = reservation.entity_id
        AND descripcion = 'E22 Demo: incidencia leve ya leída.'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-incidents-e22.incident-mild', incident.id
FROM incidencia incident
JOIN dev_fixture_registry reservation
  ON reservation.entity_id = incident.reserva_id
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-seen'
  AND incident.descripcion = 'E22 Demo: incidencia leve ya leída.'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-mild'
  );

INSERT INTO incidencia (
    reserva_id, usuario_id, gravedad, descripcion, fecha_hora, preferencia_notificacion
)
SELECT reservation.entity_id, caregiver.id, 'MODERADA',
       'E22 Demo: incidencia moderada pendiente.',
       CURRENT_TIMESTAMP, dog.preferencia_incidencia_moderada
FROM dev_fixture_registry reservation
JOIN reserva ON reserva.id = reservation.entity_id
JOIN perro dog ON dog.id = reserva.perro_id
JOIN usuarios caregiver ON caregiver.username = 'cuidador-a'
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-unseen'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-moderate'
  )
  AND NOT EXISTS (
      SELECT 1 FROM incidencia
      WHERE reserva_id = reservation.entity_id
        AND descripcion = 'E22 Demo: incidencia moderada pendiente.'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-incidents-e22.incident-moderate', incident.id
FROM incidencia incident
JOIN dev_fixture_registry reservation
  ON reservation.entity_id = incident.reserva_id
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-unseen'
  AND incident.descripcion = 'E22 Demo: incidencia moderada pendiente.'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-moderate'
  );

INSERT INTO incidencia (
    reserva_id, usuario_id, gravedad, descripcion, fecha_hora, preferencia_notificacion
)
SELECT reservation.entity_id, caregiver.id, 'GRAVE',
       'E22 Demo: incidencia grave pendiente.',
       CURRENT_TIMESTAMP, dog.preferencia_incidencia_grave
FROM dev_fixture_registry reservation
JOIN reserva ON reserva.id = reservation.entity_id
JOIN perro dog ON dog.id = reserva.perro_id
JOIN usuarios caregiver ON caregiver.username = 'cuidador-a'
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-unseen'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-severe'
  )
  AND NOT EXISTS (
      SELECT 1 FROM incidencia
      WHERE reserva_id = reservation.entity_id
        AND descripcion = 'E22 Demo: incidencia grave pendiente.'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-incidents-e22.incident-severe', incident.id
FROM incidencia incident
JOIN dev_fixture_registry reservation
  ON reservation.entity_id = incident.reserva_id
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-unseen'
  AND incident.descripcion = 'E22 Demo: incidencia grave pendiente.'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-severe'
  );

INSERT INTO incidencia (
    reserva_id, usuario_id, gravedad, descripcion, fecha_hora, preferencia_notificacion
)
SELECT reservation.entity_id, caregiver.id, 'GRAVE',
       'E22 Demo privada: incidencia de otro tutor.',
       CURRENT_TIMESTAMP, dog.preferencia_incidencia_grave
FROM dev_fixture_registry reservation
JOIN reserva ON reserva.id = reservation.entity_id
JOIN perro dog ON dog.id = reserva.perro_id
JOIN usuarios caregiver ON caregiver.username = 'cuidador-a'
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-other'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-other'
  )
  AND NOT EXISTS (
      SELECT 1 FROM incidencia
      WHERE reserva_id = reservation.entity_id
        AND descripcion = 'E22 Demo privada: incidencia de otro tutor.'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-incidents-e22.incident-other', incident.id
FROM incidencia incident
JOIN dev_fixture_registry reservation
  ON reservation.entity_id = incident.reserva_id
WHERE reservation.fixture_key = 'tutor-summary-e21.reservation-other'
  AND incident.descripcion = 'E22 Demo privada: incidencia de otro tutor.'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-incidents-e22.incident-other'
  );

INSERT INTO incidencia_lectura (incidencia_id, tutor_id, leida_en)
SELECT incident.entity_id, account.tutor_id, CURRENT_TIMESTAMP
FROM dev_fixture_registry incident
JOIN usuarios account ON account.username = 'portal-a'
WHERE incident.fixture_key = 'tutor-incidents-e22.incident-mild'
  AND NOT EXISTS (
      SELECT 1 FROM incidencia_lectura reading
      WHERE reading.incidencia_id = incident.entity_id
        AND reading.tutor_id = account.tutor_id
  );

SELECT account.username, dog.nombre AS perro, incident.gravedad,
       incident.descripcion, reading.leida_en IS NOT NULL AS leida_por_tutor
FROM dev_fixture_registry incident_ref
JOIN incidencia incident ON incident.id = incident_ref.entity_id
JOIN reserva reservation ON reservation.id = incident.reserva_id
JOIN perro dog ON dog.id = reservation.perro_id
JOIN usuarios account ON account.tutor_id = dog.tutor_id
LEFT JOIN incidencia_lectura reading
       ON reading.incidencia_id = incident.id AND reading.tutor_id = account.tutor_id
WHERE incident_ref.fixture_key LIKE 'tutor-incidents-e22.incident-%'
ORDER BY incident.fecha_hora DESC, incident.id DESC;

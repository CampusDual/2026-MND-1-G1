-- Datos aditivos para consultar reservas desde el portal de tutor.
-- Ejecutar manualmente solo en la base HSQLDB local (perfil p); no borra ni actualiza datos existentes.

CREATE TABLE IF NOT EXISTS dev_fixture_registry (
    fixture_key VARCHAR(120) PRIMARY KEY,
    entity_id BIGINT NOT NULL
);

INSERT INTO tutor (centro_id, nombre, apellidos, dni, email, telefono)
SELECT center.id, 'Alex', 'Tutor Reservas Demo', 'DEMO-TUTOR-RES-01',
       'tutor-reservas@guarderiademo.test', '981000201'
FROM centro center
WHERE center.cif = 'B00000000'
  AND center.tipo = 'PROPIA'
  AND NOT EXISTS (SELECT 1 FROM tutor WHERE dni = 'DEMO-TUTOR-RES-01');

INSERT INTO tutor (centro_id, nombre, apellidos, dni, email, telefono)
SELECT center.id, 'Rita', 'Tutor Reservas Ajeno', 'DEMO-TUTOR-RES-02',
       'otro-tutor-reservas@guarderiademo.test', '981000202'
FROM centro center
WHERE center.cif = 'B00000000'
  AND center.tipo = 'PROPIA'
  AND NOT EXISTS (SELECT 1 FROM tutor WHERE dni = 'DEMO-TUTOR-RES-02');

INSERT INTO tutor (centro_id, nombre, apellidos, dni, email, telefono)
SELECT center.id, 'Noa', 'Tutor Sin Reservas Demo', 'DEMO-TUTOR-RES-03',
       'tutor-reservas-vacio@guarderiademo.test', '981000203'
FROM centro center
WHERE center.cif = 'B00000000'
  AND center.tipo = 'PROPIA'
  AND NOT EXISTS (SELECT 1 FROM tutor WHERE dni = 'DEMO-TUTOR-RES-03');

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.tutor.own', tutor.id
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-01'
  AND NOT EXISTS (SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'tutor-reservations.tutor.own');

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.tutor.other', tutor.id
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-02'
  AND NOT EXISTS (SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'tutor-reservations.tutor.other');

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.tutor.empty', tutor.id
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-03'
  AND NOT EXISTS (SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'tutor-reservations.tutor.empty');

INSERT INTO usuarios
    (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo, tutor_id)
SELECT tutor.centro_id, r.id, tutor.nombre, tutor.apellidos, 'DEMO-USER-RES-01',
       'tutor-reservas@guarderiademo.test', 'tutor-reservas-demo', source_user.password_hash, TRUE, tutor.id
FROM tutor
JOIN rol r ON r.nombre = 'TUTOR'
JOIN usuarios source_user ON source_user.username = 'tutor'
WHERE tutor.dni = 'DEMO-TUTOR-RES-01'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'tutor-reservas-demo');

INSERT INTO usuarios
    (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo, tutor_id)
SELECT tutor.centro_id, r.id, tutor.nombre, tutor.apellidos, 'DEMO-USER-RES-02',
       'otro-tutor-reservas@guarderiademo.test', 'otro-tutor-reservas-demo', source_user.password_hash, TRUE, tutor.id
FROM tutor
JOIN rol r ON r.nombre = 'TUTOR'
JOIN usuarios source_user ON source_user.username = 'tutor'
WHERE tutor.dni = 'DEMO-TUTOR-RES-02'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'otro-tutor-reservas-demo');

INSERT INTO usuarios
    (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo, tutor_id)
SELECT tutor.centro_id, r.id, tutor.nombre, tutor.apellidos, 'DEMO-USER-RES-03',
       'tutor-reservas-vacio@guarderiademo.test', 'tutor-reservas-vacio', source_user.password_hash, TRUE, tutor.id
FROM tutor
JOIN rol r ON r.nombre = 'TUTOR'
JOIN usuarios source_user ON source_user.username = 'tutor'
WHERE tutor.dni = 'DEMO-TUTOR-RES-03'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'tutor-reservas-vacio');

INSERT INTO perro (centro_id, tutor_id, nombre, raza, tamano, activo)
SELECT tutor.centro_id, tutor.id, 'Luna Reservas Demo', 'Mestiza', 'MEDIANO', TRUE
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-01'
  AND NOT EXISTS (
      SELECT 1 FROM perro WHERE tutor_id = tutor.id AND nombre = 'Luna Reservas Demo'
  );

INSERT INTO perro (centro_id, tutor_id, nombre, raza, tamano, activo)
SELECT tutor.centro_id, tutor.id, 'Nube Sin Reservas Demo', 'Mestiza', 'PEQUENO', TRUE
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-01'
  AND NOT EXISTS (
      SELECT 1 FROM perro WHERE tutor_id = tutor.id AND nombre = 'Nube Sin Reservas Demo'
  );

INSERT INTO perro (centro_id, tutor_id, nombre, raza, tamano, activo)
SELECT tutor.centro_id, tutor.id, 'Perro Ajeno Reservas Demo', 'Mestizo', 'GRANDE', TRUE
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-02'
  AND NOT EXISTS (
      SELECT 1 FROM perro WHERE tutor_id = tutor.id AND nombre = 'Perro Ajeno Reservas Demo'
  );

INSERT INTO perro (centro_id, tutor_id, nombre, raza, tamano, activo)
SELECT tutor.centro_id, tutor.id, 'Perro Sin Reservas Demo', 'Mestizo', 'PEQUENO', TRUE
FROM tutor
WHERE tutor.dni = 'DEMO-TUTOR-RES-03'
  AND NOT EXISTS (
      SELECT 1 FROM perro WHERE tutor_id = tutor.id AND nombre = 'Perro Sin Reservas Demo'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.dog.own', dog.id
FROM perro dog
JOIN tutor ON tutor.id = dog.tutor_id
WHERE tutor.dni = 'DEMO-TUTOR-RES-01'
  AND dog.nombre = 'Luna Reservas Demo'
  AND NOT EXISTS (SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'tutor-reservations.dog.own');

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.dog.empty', dog.id
FROM perro dog
JOIN tutor ON tutor.id = dog.tutor_id
WHERE tutor.dni = 'DEMO-TUTOR-RES-01'
  AND dog.nombre = 'Nube Sin Reservas Demo'
  AND NOT EXISTS (SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'tutor-reservations.dog.empty');

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.dog.other', dog.id
FROM perro dog
JOIN tutor ON tutor.id = dog.tutor_id
WHERE tutor.dni = 'DEMO-TUTOR-RES-02'
  AND dog.nombre = 'Perro Ajeno Reservas Demo'
  AND NOT EXISTS (SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'tutor-reservations.dog.other');

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.dog.empty-tutor', dog.id
FROM perro dog
JOIN tutor ON tutor.id = dog.tutor_id
WHERE tutor.dni = 'DEMO-TUTOR-RES-03'
  AND dog.nombre = 'Perro Sin Reservas Demo'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.dog.empty-tutor'
  );

INSERT INTO reserva (perro_id, fecha, modalidad, estado)
SELECT dog.entity_id, CURRENT_DATE - 3, 'DIA_COMPLETO', 'CANCELADA'
FROM dev_fixture_registry dog
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.cancelled'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.reservation.cancelled', reservation.id
FROM reserva reservation
JOIN dev_fixture_registry dog ON dog.entity_id = reservation.perro_id
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND reservation.fecha = CURRENT_DATE - 3
  AND reservation.estado = 'CANCELADA'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.cancelled'
  );

INSERT INTO reserva (perro_id, fecha, modalidad, estado)
SELECT dog.entity_id, CURRENT_DATE - 2, 'DIA_COMPLETO', 'COMPLETADA'
FROM dev_fixture_registry dog
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.completed'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.reservation.completed', reservation.id
FROM reserva reservation
JOIN dev_fixture_registry dog ON dog.entity_id = reservation.perro_id
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND reservation.fecha = CURRENT_DATE - 2
  AND reservation.estado = 'COMPLETADA'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.completed'
  );

INSERT INTO reserva (perro_id, fecha, modalidad, estado)
SELECT dog.entity_id, CURRENT_DATE + 2, 'DIA_COMPLETO', 'CONFIRMADA'
FROM dev_fixture_registry dog
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.confirmed'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.reservation.confirmed', reservation.id
FROM reserva reservation
JOIN dev_fixture_registry dog ON dog.entity_id = reservation.perro_id
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND reservation.fecha = CURRENT_DATE + 2
  AND reservation.estado = 'CONFIRMADA'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.confirmed'
  );

INSERT INTO reserva (perro_id, fecha, modalidad, estado)
SELECT dog.entity_id, CURRENT_DATE + 3, 'DIA_COMPLETO', 'PENDIENTE'
FROM dev_fixture_registry dog
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.pending'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.reservation.pending', reservation.id
FROM reserva reservation
JOIN dev_fixture_registry dog ON dog.entity_id = reservation.perro_id
WHERE dog.fixture_key = 'tutor-reservations.dog.own'
  AND reservation.fecha = CURRENT_DATE + 3
  AND reservation.estado = 'PENDIENTE'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.pending'
  );

INSERT INTO reserva (perro_id, fecha, modalidad, estado)
SELECT dog.entity_id, CURRENT_DATE + 4, 'DIA_COMPLETO', 'CONFIRMADA'
FROM dev_fixture_registry dog
WHERE dog.fixture_key = 'tutor-reservations.dog.other'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.other'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'tutor-reservations.reservation.other', reservation.id
FROM reserva reservation
JOIN dev_fixture_registry dog ON dog.entity_id = reservation.perro_id
WHERE dog.fixture_key = 'tutor-reservations.dog.other'
  AND reservation.fecha = CURRENT_DATE + 4
  AND reservation.estado = 'CONFIRMADA'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry
      WHERE fixture_key = 'tutor-reservations.reservation.other'
  );

-- Datos locales para probar la organización de grupos, cuidadores y bloqueos.
-- Requiere V26, seed-reception-demo.sql y seed-grooming-requests-demo.sql.
-- Ejecutar solo en HSQLDB local; no se ejecuta al arrancar ni modifica registros existentes.

CREATE TABLE IF NOT EXISTS dev_fixture_registry (
    fixture_key VARCHAR(120) PRIMARY KEY,
    entity_id BIGINT NOT NULL
);

INSERT INTO centro (nombre, tipo, cif, direccion, activo)
SELECT 'Centro sin grupos Entrega 32', 'PROPIA', 'B00000007', 'Dirección ficticia', TRUE
FROM centro propio
WHERE propio.cif = 'B00000000'
  AND NOT EXISTS (SELECT 1 FROM centro WHERE cif = 'B00000007');

INSERT INTO usuarios (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
SELECT c.id, r.id, 'Gerente', 'Grupos Vacío Demo', 'E32-GER-VACIO',
       'gerente-grupos-vacio@guarderiademo.test', 'gerente-grupos-vacio', admin.password_hash, TRUE
FROM centro c
JOIN rol r ON r.nombre = 'GERENTE'
JOIN usuarios admin ON admin.username = 'admin'
WHERE c.cif = 'B00000007'
  AND c.tipo = 'PROPIA'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'gerente-grupos-vacio');

INSERT INTO usuarios (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
SELECT c.id, r.id, 'Cuidador', 'Grupos Asignado Demo', 'E32-CUID-ASIG',
       'e32-cuidador-asignado@guarderiademo.test', 'e32-cuidador-asignado', admin.password_hash, TRUE
FROM centro c
JOIN rol r ON r.nombre = 'CUIDADOR'
JOIN usuarios admin ON admin.username = 'admin'
WHERE c.cif = 'B00000000'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'e32-cuidador-asignado');

INSERT INTO usuarios (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
SELECT c.id, r.id, 'Cuidador', 'Grupos Libre Demo', 'E32-CUID-LIBRE',
       'e32-cuidador-libre@guarderiademo.test', 'e32-cuidador-libre', admin.password_hash, TRUE
FROM centro c
JOIN rol r ON r.nombre = 'CUIDADOR'
JOIN usuarios admin ON admin.username = 'admin'
WHERE c.cif = 'B00000000'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'e32-cuidador-libre');

INSERT INTO usuarios (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
SELECT c.id, r.id, 'Cuidador', 'Grupos Otro Centro Demo', 'E32-CUID-AJENO',
       'e32-cuidador-ajeno@guarderiademo.test', 'e32-cuidador-ajeno', admin.password_hash, TRUE
FROM centro c
JOIN rol r ON r.nombre = 'CUIDADOR'
JOIN usuarios admin ON admin.username = 'admin'
WHERE c.cif = 'B00000002'
  AND c.tipo = 'PROPIA'
  AND NOT EXISTS (SELECT 1 FROM usuarios WHERE username = 'e32-cuidador-ajeno');

INSERT INTO grupo (centro_id, nombre, sala, capacidad_max, turno, activo, cuidador_id)
SELECT c.id, 'Grupo Entrega 32 Demo', 'Sala Entrega 32', 12, 'MANANA', TRUE, caregiver.id
FROM centro c
JOIN usuarios caregiver ON caregiver.username = 'e32-cuidador-asignado'
WHERE c.cif = 'B00000000'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group'
  )
  AND NOT EXISTS (
      SELECT 1 FROM grupo WHERE centro_id = c.id AND nombre = 'Grupo Entrega 32 Demo'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'manager.groups.group', g.id
FROM grupo g
JOIN centro c ON c.id = g.centro_id
WHERE c.cif = 'B00000000'
  AND g.nombre = 'Grupo Entrega 32 Demo'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group'
  );

INSERT INTO grupo_dia_semana (grupo_id, dia_semana, orden)
SELECT entity_id, 1, 0 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.group'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group.days'
  )
  AND NOT EXISTS (SELECT 1 FROM grupo_dia_semana WHERE grupo_id = entity_id AND dia_semana = 1);
INSERT INTO grupo_dia_semana (grupo_id, dia_semana, orden)
SELECT entity_id, 2, 1 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.group'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group.days'
  )
  AND NOT EXISTS (SELECT 1 FROM grupo_dia_semana WHERE grupo_id = entity_id AND dia_semana = 2);
INSERT INTO grupo_dia_semana (grupo_id, dia_semana, orden)
SELECT entity_id, 3, 2 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.group'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group.days'
  )
  AND NOT EXISTS (SELECT 1 FROM grupo_dia_semana WHERE grupo_id = entity_id AND dia_semana = 3);
INSERT INTO grupo_dia_semana (grupo_id, dia_semana, orden)
SELECT entity_id, 4, 3 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.group'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group.days'
  )
  AND NOT EXISTS (SELECT 1 FROM grupo_dia_semana WHERE grupo_id = entity_id AND dia_semana = 4);
INSERT INTO grupo_dia_semana (grupo_id, dia_semana, orden)
SELECT entity_id, 5, 4 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.group'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group.days'
  )
  AND NOT EXISTS (SELECT 1 FROM grupo_dia_semana WHERE grupo_id = entity_id AND dia_semana = 5);

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'manager.groups.group.days', entity_id
FROM dev_fixture_registry
WHERE fixture_key = 'manager.groups.group'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.group.days'
  );

INSERT INTO franja_actividad_comun
    (centro_id, hora_inicio, hora_fin, motivo, activo, creado_por, creado_en, actualizado_por, actualizado_en)
SELECT c.id, TIME '14:00:00', TIME '15:00:00', 'Comida Entrega 32 Demo', TRUE,
       manager.id, CURRENT_TIMESTAMP, manager.id, CURRENT_TIMESTAMP
FROM centro c
JOIN usuarios manager ON manager.username = 'gerente'
WHERE c.cif = 'B00000000'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block'
  )
  AND NOT EXISTS (
      SELECT 1 FROM franja_actividad_comun existing
      WHERE existing.centro_id = c.id AND existing.motivo = 'Comida Entrega 32 Demo'
  );

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'manager.groups.block', b.id
FROM franja_actividad_comun b
JOIN centro c ON c.id = b.centro_id
WHERE c.cif = 'B00000000'
  AND b.motivo = 'Comida Entrega 32 Demo'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block'
  );

INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
SELECT entity_id, 1, 0 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block.days'
  )
  AND NOT EXISTS (SELECT 1 FROM franja_actividad_comun_dia WHERE franja_id = entity_id AND dia_semana = 1);
INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
SELECT entity_id, 2, 1 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block.days'
  )
  AND NOT EXISTS (SELECT 1 FROM franja_actividad_comun_dia WHERE franja_id = entity_id AND dia_semana = 2);
INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
SELECT entity_id, 3, 2 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block.days'
  )
  AND NOT EXISTS (SELECT 1 FROM franja_actividad_comun_dia WHERE franja_id = entity_id AND dia_semana = 3);
INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
SELECT entity_id, 4, 3 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block.days'
  )
  AND NOT EXISTS (SELECT 1 FROM franja_actividad_comun_dia WHERE franja_id = entity_id AND dia_semana = 4);
INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
SELECT entity_id, 5, 4 FROM dev_fixture_registry fixture
WHERE fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block.days'
  )
  AND NOT EXISTS (SELECT 1 FROM franja_actividad_comun_dia WHERE franja_id = entity_id AND dia_semana = 5);

INSERT INTO dev_fixture_registry (fixture_key, entity_id)
SELECT 'manager.groups.block.days', entity_id
FROM dev_fixture_registry
WHERE fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM dev_fixture_registry WHERE fixture_key = 'manager.groups.block.days'
  );

INSERT INTO auditoria_franja_actividad_comun (franja_id, accion, dias_nuevos, hora_inicio_nueva,
                                               hora_fin_nueva, motivo_nuevo, usuario_id, modificado_en)
SELECT fixture.entity_id, 'CREATED', '1,2,3,4,5', TIME '14:00:00', TIME '15:00:00',
       'Comida Entrega 32 Demo', manager.id, CURRENT_TIMESTAMP
FROM dev_fixture_registry fixture
JOIN usuarios manager ON manager.username = 'gerente'
WHERE fixture.fixture_key = 'manager.groups.block'
  AND NOT EXISTS (
      SELECT 1 FROM auditoria_franja_actividad_comun audit
      WHERE audit.franja_id = fixture.entity_id AND audit.accion = 'CREATED'
  );

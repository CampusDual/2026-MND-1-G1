-- Añade un cuidado del día para consultar la actividad de guardería como gerente.
-- Ejecutar solo en HSQLDB local después de los fixtures de recepción y grupos.
-- No elimina registros ni reemplaza cuidados creados manualmente.

INSERT INTO registro_diario (reserva_id, usuario_id, tipo, fecha_hora, notas)
SELECT reservation.id, group_record.cuidador_id, 'COMIDA', CURRENT_TIMESTAMP,
       'Comida de demostración para consulta de gerencia'
FROM reserva reservation
JOIN perro dog ON dog.id = reservation.perro_id
JOIN dev_fixture_registry dog_fixture
  ON dog_fixture.entity_id = dog.id
 AND dog_fixture.fixture_key = 'reception.dog.luna.ana'
JOIN grupo group_record ON group_record.id = reservation.grupo_id
JOIN centro center ON center.id = group_record.centro_id
WHERE center.cif = 'B00000000'
  AND reservation.fecha = CURRENT_DATE
  AND reservation.estado <> 'CANCELADA'
  AND group_record.activo = TRUE
  AND group_record.cuidador_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM registro_diario existing
      WHERE existing.reserva_id = reservation.id
        AND existing.tipo = 'COMIDA'
        AND CAST(existing.fecha_hora AS DATE) = CURRENT_DATE
  );

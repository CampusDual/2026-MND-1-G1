package com.campusdual.cd2026mnd1g1;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class ManagerDailyOperationsControllerITTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long centerId;
    private String managerUsername;
    private String receptionistUsername;
    private long caregiverId;
    private long groomerId;

    @BeforeEach
    void createCenterAndUsers() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        this.centerId = createCenter("PROPIA", suffix);
        this.managerUsername = "daily-manager-" + suffix;
        createUser(this.managerUsername, this.centerId, "GERENTE", suffix + "m");
        this.receptionistUsername = "daily-reception-" + suffix;
        createUser(this.receptionistUsername, this.centerId, "RECEPCIONISTA", suffix + "r");
        this.caregiverId = createUser("daily-caregiver-" + suffix, this.centerId, "CUIDADOR", suffix + "c");
        this.groomerId = createUser("daily-groomer-" + suffix, this.centerId, "PELUQUERO", suffix + "g");
    }

    @Test
    void managerReadsOwnProfessionalsAgendasDailyServicesAndApprovedObservations() throws Exception {
        LocalDate date = LocalDate.now().with(TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
        long groupId = createGroup(date);
        long daycareDogId = createDog(this.centerId, "Perro guardería");
        long reservationId = createReservation(daycareDogId, groupId, date);
        insertCareEvent(reservationId, this.caregiverId, date.atTime(12, 0));
        insertCheckRecord(reservationId, this.caregiverId, "ENTRADA", date.atTime(8, 0));
        insertCheckRecord(reservationId, this.caregiverId, "SALIDA", date.atTime(16, 0));
        createBlockedSlot(date.getDayOfWeek().getValue());

        long serviceId = createGroomingService(this.centerId);
        long groomingDogId = createDog(this.centerId, "Perro peluquería");
        long appointmentId = createAppointment(
                groomingDogId,
                serviceId,
                this.groomerId,
                date.atTime(10, 0),
                "COMPLETADA"
        );
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria_realizado (cita_id, peluquero_id, realizado_en, observaciones)
                VALUES (?, ?, ?, ?)
                """, appointmentId, this.groomerId, Timestamp.valueOf(date.atTime(11, 0)),
                "Trabajo interno aprobado");
        long pendingAppointmentId = createAppointment(
                createDog(this.centerId, "Perro pendiente"),
                serviceId,
                null,
                date.atTime(12, 0),
                "PENDIENTE_ASIGNACION"
        );
        long cancelledAppointmentId = createAppointment(
                createDog(this.centerId, "Perro cancelado"),
                serviceId,
                this.groomerId,
                date.atTime(13, 0),
                "CANCELADA"
        );

        long foreignCenterId = createCenter("PROPIA", UUID.randomUUID().toString().substring(0, 12));
        long foreignCaregiverId = createUser(
                "foreign-caregiver-" + UUID.randomUUID(),
                foreignCenterId,
                "CUIDADOR",
                UUID.randomUUID().toString().substring(0, 10)
        );
        createGroup(foreignCenterId, foreignCaregiverId, date.getDayOfWeek().getValue());
        long foreignGroomerId = createUser(
                "foreign-groomer-" + UUID.randomUUID(),
                foreignCenterId,
                "PELUQUERO",
                UUID.randomUUID().toString().substring(0, 10)
        );
        long foreignDogId = createDog(foreignCenterId, "Perro de otro centro");
        long foreignDogReservationId = createReservation(foreignDogId, groupId, date);
        long foreignAppointmentId = createAppointment(
                foreignDogId,
                createGroomingService(foreignCenterId),
                foreignGroomerId,
                date.atTime(12, 0),
                "COMPLETADA"
        );

        this.mockMvc.perform(get("/api/gerente/profesionales"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/gerente/profesionales")
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/gerente/profesionales")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
        this.mockMvc.perform(get("/api/gerente/profesionales")
                        .queryParam("role", "CUIDADOR")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(this.caregiverId))
                .andExpect(jsonPath("$[0].groupId").value(groupId));
        this.mockMvc.perform(get("/api/gerente/profesionales")
                        .queryParam("role", "ADMIN")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(get("/api/gerente/profesionales/{id}/agenda", this.caregiverId)
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shift").value("MANANA"))
                .andExpect(jsonPath("$.workDays[0]").value(date.getDayOfWeek().getValue()))
                .andExpect(jsonPath("$.daycareServices.length()").value(1))
                .andExpect(jsonPath("$.daycareServices[0].dogId").value(daycareDogId))
                .andExpect(jsonPath("$.daycareServices[0].careEvents[0].type").value("COMIDA"))
                .andExpect(jsonPath("$.daycareServices[0].arrivalAt").exists())
                .andExpect(jsonPath("$.daycareServices[0].departureAt").exists())
                .andExpect(jsonPath("$.blockedActivities[0].reason").value("Comida"));
        this.mockMvc.perform(get("/api/gerente/servicios-del-dia/guarderia/{id}", reservationId)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogId").value(daycareDogId));
        this.mockMvc.perform(get("/api/gerente/servicios-del-dia/guarderia/{id}", foreignDogReservationId)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());

        this.mockMvc.perform(get("/api/gerente/profesionales/{id}/agenda", this.groomerId)
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groomingServices.length()").value(2))
                .andExpect(jsonPath("$.groomingServices[*].observations")
                        .value(org.hamcrest.Matchers.hasItem("Trabajo interno aprobado")));

        this.mockMvc.perform(get("/api/gerente/profesionales/{id}/agenda", foreignCaregiverId)
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());

        this.mockMvc.perform(get("/api/gerente/servicios-del-dia")
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daycareServices.length()").value(1))
                .andExpect(jsonPath("$.groomingServices.length()").value(3))
                .andExpect(jsonPath("$.groomingServices[*].observations")
                        .value(org.hamcrest.Matchers.hasItem("Trabajo interno aprobado")))
                .andExpect(jsonPath("$..status").value(org.hamcrest.Matchers.hasItems(
                        "COMPLETADA", "PENDIENTE_ASIGNACION", "CANCELADA"
                )));

        this.mockMvc.perform(get("/api/gerente/servicios-del-dia/peluqueria/{id}", appointmentId)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.observations").value("Trabajo interno aprobado"));

        this.mockMvc.perform(get("/api/gerente/servicios-del-dia/peluqueria/{id}", foreignAppointmentId)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/gerente/servicios-del-dia")
                        .queryParam("date", date.plusDays(2).toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.daycareServices.length()").value(0))
                .andExpect(jsonPath("$.groomingServices.length()").value(0));
        this.mockMvc.perform(get("/api/gerente/servicios-del-dia")
                        .queryParam("date", "no-es-fecha")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());

        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reserva WHERE id = ?", Integer.class, reservationId
        ));
        assertEquals("COMPLETADA", this.jdbcTemplate.queryForObject(
                "SELECT estado FROM cita_peluqueria WHERE id = ?", String.class, appointmentId
        ));
        assertEquals("PENDIENTE_ASIGNACION", this.jdbcTemplate.queryForObject(
                "SELECT estado FROM cita_peluqueria WHERE id = ?", String.class, pendingAppointmentId
        ));
        assertEquals("CANCELADA", this.jdbcTemplate.queryForObject(
                "SELECT estado FROM cita_peluqueria WHERE id = ?", String.class, cancelledAppointmentId
        ));
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM registro_diario WHERE reserva_id = ?", Integer.class, reservationId
        ));
    }

    private long createCenter(String type, String suffix) {
        String cif = "D" + suffix;
        this.jdbcTemplate.update("""
                INSERT INTO centro (nombre, tipo, cif, direccion, activo)
                VALUES (?, ?, ?, 'Dirección ficticia', TRUE)
                """, "Centro supervisión " + suffix, type, cif);
        return this.jdbcTemplate.queryForObject("SELECT id FROM centro WHERE cif = ?", Long.class, cif);
    }

    private long createUser(String username, long userCenterId, String roleName, String suffix) {
        long roleId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM rol WHERE nombre = ?", Long.class, roleName
        );
        String passwordHash = this.jdbcTemplate.queryForObject(
                "SELECT password_hash FROM usuarios WHERE username = 'admin'", String.class
        );
        this.jdbcTemplate.update("""
                INSERT INTO usuarios
                    (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
                VALUES (?, ?, 'Usuario', ?, ?, ?, ?, ?, TRUE)
                """,
                userCenterId,
                roleId,
                username,
                "MGR-" + suffix,
                username + "@guarderiademo.test",
                username,
                passwordHash
        );
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = ?", Long.class, username
        );
    }

    private long createGroup(LocalDate date) {
        return createGroup(this.centerId, this.caregiverId, date.getDayOfWeek().getValue());
    }

    private long createGroup(long groupCenterId, long assignedCaregiverId, int dayOfWeek) {
        String name = "Agenda " + UUID.randomUUID();
        this.jdbcTemplate.update("""
                INSERT INTO grupo (centro_id, nombre, capacidad_max, turno, activo, cuidador_id)
                VALUES (?, ?, 10, 'MANANA', TRUE, ?)
                """, groupCenterId, name, assignedCaregiverId);
        long groupId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM grupo WHERE centro_id = ? AND nombre = ?", Long.class, groupCenterId, name
        );
        this.jdbcTemplate.update("""
                INSERT INTO grupo_dia_semana (grupo_id, dia_semana, orden) VALUES (?, ?, 0)
                """, groupId, dayOfWeek);
        return groupId;
    }

    private long createDog(long dogCenterId, String name) {
        this.jdbcTemplate.update("""
                INSERT INTO perro (centro_id, nombre, tamano, activo)
                VALUES (?, ?, 'MEDIANO', TRUE)
                """, dogCenterId, name + " " + UUID.randomUUID());
        return this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM perro WHERE centro_id = ?", Long.class, dogCenterId
        );
    }

    private long createReservation(long dogId, long groupId, LocalDate date) {
        this.jdbcTemplate.update("""
                INSERT INTO reserva (perro_id, grupo_id, fecha, modalidad, estado, creado_en)
                VALUES (?, ?, ?, 'DIA_COMPLETO', 'EN_CURSO', CURRENT_TIMESTAMP)
                """, dogId, groupId, date);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM reserva WHERE perro_id = ? AND fecha = ?", Long.class, dogId, date
        );
    }

    private void insertCareEvent(long reservationId, long caregiverId, LocalDateTime occurredAt) {
        this.jdbcTemplate.update("""
                INSERT INTO registro_diario (reserva_id, usuario_id, tipo, fecha_hora, notas)
                VALUES (?, ?, 'COMIDA', ?, 'Nota local de prueba')
                """, reservationId, caregiverId, Timestamp.valueOf(occurredAt));
    }

    private void insertCheckRecord(long reservationId, long userId, String type, LocalDateTime occurredAt) {
        this.jdbcTemplate.update("""
                INSERT INTO check_registro (reserva_id, usuario_id, tipo, fecha_hora)
                VALUES (?, ?, ?, ?)
                """, reservationId, userId, type, Timestamp.valueOf(occurredAt));
    }

    private void createBlockedSlot(int dayOfWeek) {
        long managerId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = ?", Long.class, this.managerUsername
        );
        this.jdbcTemplate.update("""
                INSERT INTO franja_actividad_comun
                    (centro_id, hora_inicio, hora_fin, motivo, activo, creado_por, creado_en, actualizado_por, actualizado_en)
                VALUES (?, TIME '12:00:00', TIME '13:00:00', 'Comida', TRUE, ?, CURRENT_TIMESTAMP, ?, CURRENT_TIMESTAMP)
                """, this.centerId, managerId, managerId);
        long slotId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM franja_actividad_comun WHERE centro_id = ?", Long.class, this.centerId
        );
        this.jdbcTemplate.update("""
                INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
                VALUES (?, ?, 0)
                """, slotId, dayOfWeek);
    }

    private long createGroomingService(long serviceCenterId) {
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria (centro_id, nombre, duracion_min, precio, activo)
                VALUES (?, ?, 60, 10.00, TRUE)
                """, serviceCenterId, "Corte " + UUID.randomUUID());
        return this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM servicio_peluqueria WHERE centro_id = ?", Long.class, serviceCenterId
        );
    }

    private long createAppointment(
            long dogId,
            long serviceId,
            Long assignedGroomerId,
            LocalDateTime startAt,
            String status
    ) {
        this.jdbcTemplate.update("""
                INSERT INTO cita_peluqueria
                    (perro_id, peluquero_id, inicio, duracion_min, lugar, estado)
                VALUES (?, ?, ?, 60, 'EN_INSTALACIONES', ?)
                """, dogId, assignedGroomerId, Timestamp.valueOf(startAt), status);
        long appointmentId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM cita_peluqueria WHERE perro_id = ?", Long.class, dogId
        );
        this.jdbcTemplate.update(
                "INSERT INTO cita_servicio (cita_id, servicio_id) VALUES (?, ?)", appointmentId, serviceId
        );
        return appointmentId;
    }

    private String basicAuthorization(String username) {
        String credentials = username + ":admin1234";
        return "Basic " + Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );
    }
}

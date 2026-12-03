package com.campusdual.cd2026mnd1g1;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class ManagerGroupManagementControllerITTest {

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
    void createOperationalAccounts() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        this.centerId = createCenter("PROPIA", suffix);
        this.managerUsername = "group-manager-" + suffix;
        this.receptionistUsername = "group-reception-" + suffix;
        createUser(this.managerUsername, this.centerId, "GERENTE", suffix + "m");
        createUser(this.receptionistUsername, this.centerId, "RECEPCIONISTA", suffix + "r");
        this.caregiverId = createUser("caregiver-" + suffix, this.centerId, "CUIDADOR", suffix + "c");
        this.groomerId = createUser("groomer-" + suffix, this.centerId, "PELUQUERO", suffix + "g");
    }

    @Test
    void managerCreatesGroupsAndReassignmentMovesCaregiverWithAudit() throws Exception {
        this.mockMvc.perform(get("/api/gerente/grupos"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/gerente/grupos")
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/gerente/grupos")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/api/gerente/cuidadores")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].caregiverId").value(this.caregiverId));

        long firstGroupId = createGroup("Manada A", 6);
        long secondGroupId = createGroup("Manada B", 8);

        this.mockMvc.perform(put("/api/gerente/grupos/{groupId}/cuidador", firstGroupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"caregiverId\":" + this.caregiverId + "}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.caregiverId").value(this.caregiverId));

        this.mockMvc.perform(put("/api/gerente/grupos/{groupId}/cuidador", secondGroupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"caregiverId\":" + this.caregiverId + "}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groupId").value(secondGroupId));

        this.mockMvc.perform(get("/api/gerente/grupos")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        assertEquals(0, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM grupo WHERE id = ? AND cuidador_id IS NOT NULL",
                Integer.class,
                firstGroupId
        ));

        this.mockMvc.perform(put("/api/gerente/grupos/{groupId}", secondGroupId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name":"Manada B actualizada","room":"Sala 2","shift":"TARDE",
                                 "daysOfWeek":[2,4,6],"capacityMax":12}
                                """)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Manada B actualizada"))
                .andExpect(jsonPath("$.shift").value("TARDE"))
                .andExpect(jsonPath("$.daysOfWeek.length()").value(3))
                .andExpect(jsonPath("$.capacityMax").value(12));

        this.mockMvc.perform(post("/api/gerente/grupos")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"name":"Grupo inválido","room":null,"shift":"DOMINGO",
                                 "daysOfWeek":[7],"capacityMax":0}
                                """)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());

        long foreignCenterId = createCenter("PROPIA", UUID.randomUUID().toString().substring(0, 12));
        long foreignCaregiverId = createUser(
                "foreign-caregiver-" + UUID.randomUUID(),
                foreignCenterId,
                "CUIDADOR",
                UUID.randomUUID().toString().substring(0, 10)
        );
        this.mockMvc.perform(put("/api/gerente/grupos/{groupId}/cuidador", secondGroupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"caregiverId\":" + foreignCaregiverId + "}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(put("/api/gerente/grupos/{groupId}/cuidador", secondGroupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"caregiverId\":" + this.groomerId + "}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());

        assertEquals(2, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auditoria_grupo WHERE accion = 'CAREGIVER_ASSIGNED'",
                Integer.class
        ));
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auditoria_grupo WHERE accion = 'CAREGIVER_UNASSIGNED'",
                Integer.class
        ));
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cambio_aforo_grupo WHERE grupo_id = ?",
                Integer.class,
                secondGroupId
        ));
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM grupo WHERE id = ? AND cuidador_id = ?",
                Integer.class,
                secondGroupId,
                this.caregiverId
        ));
        assertEquals(this.centerId, this.jdbcTemplate.queryForObject(
                "SELECT centro_id FROM grupo WHERE id = ?",
                Long.class,
                firstGroupId
        ));

        this.mockMvc.perform(delete("/api/gerente/grupos/{groupId}", firstGroupId)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNoContent());
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auditoria_grupo WHERE grupo_id = ? AND accion = 'DEACTIVATED'",
                Integer.class,
                firstGroupId
        ));
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM grupo WHERE id = ? AND activo = FALSE",
                Integer.class,
                firstGroupId
        ));
        this.mockMvc.perform(get("/api/recepcion/grupos")
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(secondGroupId));

        long dogId = createDog();
        LocalDate nextMonday = LocalDate.now().with(TemporalAdjusters.next(java.time.DayOfWeek.MONDAY));
        this.mockMvc.perform(post("/api/recepcion/reservas")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"dogId":%d,"groupId":%d,"date":"%s","modality":"DIA_COMPLETO"}
                                """.formatted(dogId, firstGroupId, nextMonday))
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isNotFound());
        assertEquals(0, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reserva WHERE perro_id = ?",
                Integer.class,
                dogId
        ));
    }

    @Test
    void managerManagesRecurringBlockedActivitiesAndRetainsAudit() throws Exception {
        this.mockMvc.perform(post("/api/gerente/franjas-bloqueadas")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"daysOfWeek":[1,2,3,4,5],"startTime":"14:00:00",
                                 "endTime":"15:00:00","reason":"Comida"}
                                """)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.daysOfWeek.length()").value(5))
                .andExpect(jsonPath("$.reason").value("Comida"));

        long slotId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM franja_actividad_comun WHERE centro_id = ?",
                Long.class,
                this.centerId
        );
        this.mockMvc.perform(put("/api/gerente/franjas-bloqueadas/{slotId}", slotId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"daysOfWeek":[1,2,3,4,5],"startTime":"13:30:00",
                                 "endTime":"14:30:00","reason":"Comida y descanso"}
                                """)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startTime").value("13:30:00"))
                .andExpect(jsonPath("$.reason").value("Comida y descanso"));

        this.mockMvc.perform(post("/api/gerente/franjas-bloqueadas")
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"daysOfWeek":[7],"startTime":"15:00:00",
                                 "endTime":"14:00:00","reason":"Inválida"}
                                """)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());

        long foreignCenterId = createCenter("PROPIA", UUID.randomUUID().toString().substring(0, 12));
        long foreignSlotId = createBlockedSlot(foreignCenterId);
        this.mockMvc.perform(put("/api/gerente/franjas-bloqueadas/{slotId}", foreignSlotId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"daysOfWeek":[1],"startTime":"14:00:00",
                                 "endTime":"15:00:00","reason":"No permitido"}
                                """)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());

        this.mockMvc.perform(delete("/api/gerente/franjas-bloqueadas/{slotId}", slotId)
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNoContent());
        this.mockMvc.perform(get("/api/gerente/franjas-bloqueadas")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        assertEquals(3, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM auditoria_franja_actividad_comun WHERE franja_id = ?",
                Integer.class,
                slotId
        ));
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM franja_actividad_comun WHERE id = ? AND activo = FALSE",
                Integer.class,
                slotId
        ));
    }

    @Test
    void blockedActivitiesRejectOverlappingAssignmentsAndReschedulesOnly() throws Exception {
        LocalDate monday = LocalDate.now().with(java.time.temporal.TemporalAdjusters.next(
                java.time.DayOfWeek.MONDAY
        ));
        createBlockedSlot(this.centerId, 1, LocalTime.of(14, 0), LocalTime.of(15, 0), "Comida");
        long serviceId = createGroomingService();
        long dogId = createDog();
        long blockedAppointmentId = createAppointment(
                dogId,
                serviceId,
                monday.atTime(13, 30),
                "PENDIENTE_ASIGNACION"
        );

        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/{id}/asignacion", blockedAppointmentId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"groomerId":%d,"location":"EN_INSTALACIONES","date":"%s","time":"13:30:00"}
                                """.formatted(this.groomerId, monday))
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMING_SLOT_BLOCKED"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Comida")));
        assertEquals("PENDIENTE_ASIGNACION", this.jdbcTemplate.queryForObject(
                "SELECT estado FROM cita_peluqueria WHERE id = ?",
                String.class,
                blockedAppointmentId
        ));

        long outsideAppointmentId = createAppointment(
                dogId,
                serviceId,
                monday.atTime(15, 0),
                "PENDIENTE_ASIGNACION"
        );
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/{id}/asignacion", outsideAppointmentId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"groomerId":%d,"location":"EN_INSTALACIONES","date":"%s","time":"15:00:00"}
                                """.formatted(this.groomerId, monday))
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"));

        long assignedAppointmentId = createAppointment(
                dogId,
                serviceId,
                monday.atTime(12, 0),
                "CONFIRMADA",
                this.groomerId
        );
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/{id}/reprogramacion", assignedAppointmentId)
                        .contentType(APPLICATION_JSON)
                        .content("""
                                {"date":"%s","time":"14:30:00"}
                                """.formatted(monday))
                        .header("Authorization", basicAuthorization(this.receptionistUsername)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMING_SLOT_BLOCKED"));
        assertEquals(monday.atTime(12, 0), this.jdbcTemplate.queryForObject(
                "SELECT inicio FROM cita_peluqueria WHERE id = ?",
                java.sql.Timestamp.class,
                assignedAppointmentId
        ).toLocalDateTime());
    }

    private long createCenter(String type, String suffix) {
        String cif = "G" + suffix;
        this.jdbcTemplate.update("""
                INSERT INTO centro (nombre, tipo, cif, direccion, activo)
                VALUES (?, ?, ?, 'Dirección ficticia', TRUE)
                """, "Centro gestión " + suffix, type, cif);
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
                "GRP-" + suffix,
                username + "@guarderiademo.test",
                username,
                passwordHash
        );
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = ?", Long.class, username
        );
    }

    private long createGroup(String name, int capacity) {
        this.jdbcTemplate.update("""
                INSERT INTO grupo (centro_id, nombre, capacidad_max)
                VALUES (?, ?, ?)
                """, this.centerId, name, capacity);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM grupo WHERE centro_id = ? AND nombre = ?",
                Long.class,
                this.centerId,
                name
        );
    }

    private long createBlockedSlot(long slotCenterId) {
        return createBlockedSlot(slotCenterId, 1, LocalTime.of(14, 0), LocalTime.of(15, 0), "Fixture");
    }

    private long createBlockedSlot(
            long slotCenterId,
            int day,
            LocalTime start,
            LocalTime end,
            String reason
    ) {
        this.jdbcTemplate.update("""
                INSERT INTO franja_actividad_comun
                    (centro_id, hora_inicio, hora_fin, motivo, activo, creado_por, creado_en, actualizado_por, actualizado_en)
                VALUES (?, ?, ?, ?, TRUE, ?, CURRENT_TIMESTAMP, ?, CURRENT_TIMESTAMP)
                """,
                slotCenterId,
                start,
                end,
                reason,
                this.jdbcTemplate.queryForObject(
                        "SELECT id FROM usuarios WHERE username = ?", Long.class, this.managerUsername
                ),
                this.jdbcTemplate.queryForObject(
                        "SELECT id FROM usuarios WHERE username = ?", Long.class, this.managerUsername
                )
        );
        long slotId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM franja_actividad_comun WHERE centro_id = ?",
                Long.class,
                slotCenterId
        );
        this.jdbcTemplate.update("""
                INSERT INTO franja_actividad_comun_dia (franja_id, dia_semana, orden)
                VALUES (?, ?, 0)
                """, slotId, day);
        return slotId;
    }

    private long createGroomingService() {
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria (centro_id, nombre, duracion_min, precio, activo)
                VALUES (?, ?, 60, 10.00, TRUE)
                """, this.centerId, "Servicio prueba " + UUID.randomUUID());
        return this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM servicio_peluqueria WHERE centro_id = ?",
                Long.class,
                this.centerId
        );
    }

    private long createDog() {
        this.jdbcTemplate.update("""
                INSERT INTO perro (centro_id, nombre, tamano, activo)
                VALUES (?, ?, 'MEDIANO', TRUE)
                """, this.centerId, "Perro cita " + UUID.randomUUID());
        return this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM perro WHERE centro_id = ?",
                Long.class,
                this.centerId
        );
    }

    private long createAppointment(long dogId, long serviceId, java.time.LocalDateTime startAt, String status) {
        return createAppointment(dogId, serviceId, startAt, status, null);
    }

    private long createAppointment(
            long dogId,
            long serviceId,
            java.time.LocalDateTime startAt,
            String status,
            Long groomerId
    ) {
        this.jdbcTemplate.update("""
                INSERT INTO cita_peluqueria
                    (perro_id, peluquero_id, creado_por_usuario_id, inicio, duracion_min, lugar, estado)
                VALUES (?, ?, ?, ?, 60, ?, ?)
                """,
                dogId,
                groomerId,
                this.jdbcTemplate.queryForObject(
                        "SELECT id FROM usuarios WHERE username = ?", Long.class, this.receptionistUsername
                ),
                java.sql.Timestamp.valueOf(startAt),
                groomerId == null ? null : "EN_INSTALACIONES",
                status
        );
        long appointmentId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM cita_peluqueria WHERE perro_id = ?",
                Long.class,
                dogId
        );
        this.jdbcTemplate.update(
                "INSERT INTO cita_servicio (cita_id, servicio_id) VALUES (?, ?)",
                appointmentId,
                serviceId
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

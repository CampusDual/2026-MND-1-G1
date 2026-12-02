package com.campusdual.cd2026mnd1g1;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Base64;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
class ManagerCapacityControllerITTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Clock receptionClock;

    private long centerId;
    private String managerUsername;

    @BeforeEach
    void createManagerAndCenter() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        this.centerId = createCenter("PROPIA", suffix);
        this.managerUsername = "manager-" + suffix;
        createUser(this.managerUsername, this.centerId, "GERENTE", suffix);
    }

    @Test
    void occupancyMatchesReservationCapacityRulesAndIsScopedToManagerCenter() throws Exception {
        long groupId = createGroup(this.centerId, "Grupo propio", 10);
        LocalDate date = nextOpenDate();
        insertReservation(groupId, date, "DIA_COMPLETO", "PENDIENTE");
        insertReservation(groupId, date, "MANANA", "CONFIRMADA");
        insertReservation(groupId, date, "TARDE", "EN_CURSO");
        insertReservation(groupId, date, "DIA_COMPLETO", "COMPLETADA");
        insertReservation(groupId, date, "DIA_COMPLETO", "CANCELADA");

        long foreignCenterId = createCenter("PROPIA", UUID.randomUUID().toString().substring(0, 12));
        createGroup(foreignCenterId, "Grupo ajeno", 100);

        this.mockMvc.perform(get("/api/gerente/ocupacion")
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupId").value(groupId))
                .andExpect(jsonPath("$[0].morningOccupied").value(3))
                .andExpect(jsonPath("$[0].morningRemaining").value(7))
                .andExpect(jsonPath("$[0].morningOccupancyPercent").value(30.0))
                .andExpect(jsonPath("$[0].afternoonOccupied").value(3))
                .andExpect(jsonPath("$[0].afternoonRemaining").value(7))
                .andExpect(jsonPath("$[0].afternoonOccupancyPercent").value(30.0));

        this.mockMvc.perform(get("/api/gerente/aforo")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupId").value(groupId))
                .andExpect(jsonPath("$[0].capacityMax").value(10));

        this.mockMvc.perform(get("/api/gerente/aforo/modificaciones")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void managerCanConfigureOwnGroupAndChangeIsAuditedAndAppliedToReservationValidation() throws Exception {
        long groupId = createGroup(this.centerId, "Grupo configurable", 3);
        LocalDate date = nextOpenDate();
        long existingDogId = createDog(this.centerId, "Perro existente");
        insertReservation(existingDogId, groupId, date, "MANANA", "CONFIRMADA");
        long reservationCountBefore = reservationCount(groupId, date);

        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", groupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"capacityMax\":0}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", groupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"capacityMax\":-1}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", groupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"capacityMax\":1.5}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", groupId)
                        .contentType(APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isBadRequest());

        long foreignCenterId = createCenter("PROPIA", UUID.randomUUID().toString().substring(0, 12));
        long foreignGroupId = createGroup(foreignCenterId, "Grupo ajeno", 4);
        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", foreignGroupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"capacityMax\":2}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isNotFound());

        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", groupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"capacityMax\":1}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacityMax").value(1));

        this.mockMvc.perform(get("/api/gerente/aforo/modificaciones")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].groupId").value(groupId))
                .andExpect(jsonPath("$[0].groupName").value("Grupo configurable"))
                .andExpect(jsonPath("$[0].previousCapacity").value(3))
                .andExpect(jsonPath("$[0].newCapacity").value(1))
                .andExpect(jsonPath("$[0].changedBy").value("Gerente " + this.managerUsername))
                .andExpect(jsonPath("$[0].changedAt").exists());

        this.mockMvc.perform(put("/api/gerente/aforo/{groupId}", groupId)
                        .contentType(APPLICATION_JSON)
                        .content("{\"capacityMax\":1}")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk());
        assertEquals(1, this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cambio_aforo_grupo WHERE grupo_id = ?",
                Integer.class,
                groupId
        ));

        long newDogId = createReservableDog(this.centerId);
        this.mockMvc.perform(post("/api/recepcion/reservas")
                        .contentType(APPLICATION_JSON)
                        .content(reservationRequest(newDogId, groupId, date))
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CAPACITY_FULL"));

        assertEquals(reservationCountBefore, reservationCount(groupId, date));
        assertEquals("CONFIRMADA", this.jdbcTemplate.queryForObject(
                "SELECT estado FROM reserva WHERE perro_id = ? AND fecha = ?",
                String.class,
                existingDogId,
                date
        ));
    }

    @Test
    void managerRoutesRequireAuthenticationManagerRoleAndValidCenterLink() throws Exception {
        LocalDate date = nextOpenDate();
        this.mockMvc.perform(get("/api/gerente/ocupacion").queryParam("date", date.toString()))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/gerente/ocupacion")
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isForbidden());

        long clientCenterId = createCenter("CLIENTE", UUID.randomUUID().toString().substring(0, 12));
        String invalidManagerUsername = "manager-invalid-" + UUID.randomUUID().toString().substring(0, 8);
        createUser(
                invalidManagerUsername,
                clientCenterId,
                "GERENTE",
                UUID.randomUUID().toString().replace("-", "").substring(0, 12)
        );
        this.mockMvc.perform(get("/api/gerente/aforo")
                        .header("Authorization", basicAuthorization(invalidManagerUsername)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MANAGER_ACCOUNT_NOT_CONFIGURED"));

        this.mockMvc.perform(get("/api/gerente/ocupacion")
                        .queryParam("date", date.toString())
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/api/gerente/aforo")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/api/gerente/aforo/modificaciones")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private long createCenter(String type, String suffix) {
        String cif = "M" + suffix;
        this.jdbcTemplate.update("""
                INSERT INTO centro (nombre, tipo, cif, direccion, activo)
                VALUES (?, ?, ?, 'Dirección ficticia', TRUE)
                """, "Centro gerente " + suffix, type, cif);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM centro WHERE cif = ?",
                Long.class,
                cif
        );
    }

    private void createUser(String username, long userCenterId, String roleName, String suffix) {
        long roleId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM rol WHERE nombre = ?",
                Long.class,
                roleName
        );
        String passwordHash = this.jdbcTemplate.queryForObject(
                "SELECT password_hash FROM usuarios WHERE username = 'admin'",
                String.class
        );
        this.jdbcTemplate.update("""
                INSERT INTO usuarios
                    (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
                VALUES (?, ?, 'Gerente', ?, ?, ?, ?, ?, TRUE)
                """,
                userCenterId,
                roleId,
                username,
                "MGR-" + suffix,
                username + "@guarderiademo.test",
                username,
                passwordHash
        );
    }

    private long createGroup(long groupCenterId, String name, int capacity) {
        this.jdbcTemplate.update("""
                INSERT INTO grupo (centro_id, nombre, capacidad_max)
                VALUES (?, ?, ?)
                """, groupCenterId, name, capacity);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM grupo WHERE centro_id = ? AND nombre = ?",
                Long.class,
                groupCenterId,
                name
        );
    }

    private long createDog(long dogCenterId, String name) {
        this.jdbcTemplate.update("""
                INSERT INTO perro (centro_id, nombre, tamano, activo)
                VALUES (?, ?, 'MEDIANO', TRUE)
                """, dogCenterId, name);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM perro WHERE centro_id = ? AND nombre = ?",
                Long.class,
                dogCenterId,
                name
        );
    }

    private long createReservableDog(long dogCenterId) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        this.jdbcTemplate.update("""
                INSERT INTO tutor (centro_id, nombre, apellidos, dni, email, telefono)
                VALUES (?, 'Tutor', 'Capacidad', ?, ?, '981000000')
                """, dogCenterId, "CAP-" + suffix, suffix + "@example.test");
        long tutorId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM tutor WHERE centro_id = ? AND dni = ?",
                Long.class,
                dogCenterId,
                "CAP-" + suffix
        );
        this.jdbcTemplate.update("""
                INSERT INTO perro (centro_id, tutor_id, nombre, tamano, activo)
                VALUES (?, ?, ?, 'MEDIANO', TRUE)
                """, dogCenterId, tutorId, "Perro reserva " + suffix);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM perro WHERE centro_id = ? AND tutor_id = ?",
                Long.class,
                dogCenterId,
                tutorId
        );
    }

    private void insertReservation(long groupId, LocalDate date, String modality, String status) {
        insertReservation(createDog(this.centerId, "Perro-" + UUID.randomUUID()), groupId, date, modality, status);
    }

    private void insertReservation(long dogId, long groupId, LocalDate date, String modality, String status) {
        this.jdbcTemplate.update("""
                INSERT INTO reserva (perro_id, grupo_id, fecha, modalidad, estado)
                VALUES (?, ?, ?, ?, ?)
                """, dogId, groupId, date, modality, status);
    }

    private long reservationCount(long groupId, LocalDate date) {
        return this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reserva WHERE grupo_id = ? AND fecha = ?",
                Long.class,
                groupId,
                date
        );
    }

    private LocalDate nextOpenDate() {
        LocalDate date = LocalDate.now(this.receptionClock);
        while (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            date = date.plusDays(1);
        }
        return date;
    }

    private String reservationRequest(long dogId, long groupId, LocalDate date) {
        return """
                {"dogId":%d,"groupId":%d,"date":"%s","modality":"MANANA"}
                """.formatted(dogId, groupId, date);
    }

    private String basicAuthorization(String username) {
        String credentials = username + ":admin1234";
        return "Basic " + Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );
    }
}

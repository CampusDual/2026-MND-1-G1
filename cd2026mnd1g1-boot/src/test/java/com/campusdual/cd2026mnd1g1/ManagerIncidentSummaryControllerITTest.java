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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.MOCK,
        properties = "spring.flyway.target=27"
)
@AutoConfigureMockMvc
class ManagerIncidentSummaryControllerITTest {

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
        this.centerId = createCenter(suffix);
        this.managerUsername = "incident-manager-" + suffix;
        createUser(this.managerUsername, this.centerId, suffix);
    }

    @Test
    void countsOnlyIncidentsFromTheManagersCenter() throws Exception {
        LocalDate today = LocalDate.now(this.receptionClock.withZone(ZoneId.of("Europe/Madrid")));
        long ownGroupId = createGroup(this.centerId, "Grupo propio");
        long ownDogId = createDog(this.centerId, "Perro propio");
        long ownReservationId = createReservation(ownDogId, ownGroupId, today);
        insertMildIncident(
                ownReservationId,
                this.managerUsername,
                "Incidencia propia",
                LocalDateTime.now(this.receptionClock)
        );

        String foreignSuffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        long foreignCenterId = createCenter(foreignSuffix);
        long foreignGroupId = createGroup(foreignCenterId, "Grupo ajeno");
        long foreignDogId = createDog(foreignCenterId, "Perro ajeno");
        long foreignReservationId = createReservation(foreignDogId, foreignGroupId, today);
        insertMildIncident(
                foreignReservationId,
                this.managerUsername,
                "Incidencia de otro centro",
                LocalDateTime.now(this.receptionClock)
        );

        this.mockMvc.perform(get("/api/gerente/incidencias/hoy")
                        .header("Authorization", basicAuthorization(this.managerUsername)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.leves").value(1))
                .andExpect(jsonPath("$.moderadas").value(0))
                .andExpect(jsonPath("$.graves").value(0));
    }

    private long createCenter(String suffix) {
        String taxId = "I" + suffix;
        this.jdbcTemplate.update("""
                INSERT INTO centro (nombre, tipo, cif, direccion, activo)
                VALUES (?, 'PROPIA', ?, 'Dirección ficticia', TRUE)
                """, "Centro incidencias " + suffix, taxId);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM centro WHERE cif = ?",
                Long.class,
                taxId
        );
    }

    private void createUser(String username, long userCenterId, String suffix) {
        long roleId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM rol WHERE nombre = 'GERENTE'",
                Long.class
        );
        String passwordHash = this.jdbcTemplate.queryForObject(
                "SELECT password_hash FROM usuarios WHERE username = 'admin'",
                String.class
        );
        this.jdbcTemplate.update("""
                INSERT INTO usuarios
                    (centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo)
                VALUES (?, ?, 'Gerente', 'Incidencias', ?, ?, ?, ?, TRUE)
                """,
                userCenterId,
                roleId,
                "INC-" + suffix,
                username + "@guarderiademo.test",
                username,
                passwordHash
        );
    }

    private long createGroup(long groupCenterId, String name) {
        this.jdbcTemplate.update("""
                INSERT INTO grupo (centro_id, nombre, capacidad_max)
                VALUES (?, ?, 10)
                """, groupCenterId, name);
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

    private long createReservation(long dogId, long groupId, LocalDate date) {
        this.jdbcTemplate.update("""
                INSERT INTO reserva (perro_id, grupo_id, fecha, modalidad, estado)
                VALUES (?, ?, ?, 'MANANA', 'CONFIRMADA')
                """, dogId, groupId, date);
        return this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM reserva WHERE perro_id = ? AND fecha = ?",
                Long.class,
                dogId,
                date
        );
    }

    private void insertMildIncident(
            long reservationId,
            String username,
            String description,
            LocalDateTime occurredAt
    ) {
        Long userId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = ?",
                Long.class,
                username
        );
        this.jdbcTemplate.update("""
                INSERT INTO incidencia (
                    reserva_id, usuario_id, gravedad, descripcion, fecha_hora, preferencia_notificacion
                )
                SELECT r.id, ?, 'LEVE', ?, ?, p.preferencia_incidencia_leve
                FROM reserva r
                JOIN perro p ON p.id = r.perro_id
                WHERE r.id = ?
                """, userId, description, occurredAt, reservationId);
    }

    private String basicAuthorization(String username) {
        String credentials = username + ":admin1234";
        return "Basic " + Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );
    }
}

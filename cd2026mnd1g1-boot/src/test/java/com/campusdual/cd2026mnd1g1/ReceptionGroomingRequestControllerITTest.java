package com.campusdual.cd2026mnd1g1;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
class ReceptionGroomingRequestControllerITTest {

    private static final String CENTER_CIF = "B00000000";
    private static final LocalDate REQUEST_DATE = LocalDate.of(2026, 11, 25);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/1/reprogramacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/1/cancelacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/recepcion/peluqueros"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/recepcion/peluqueros/0/agenda")
                        .queryParam("date", REQUEST_DATE.toString()))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/1/asignacion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tutorRoleCannotReadReceptionGroomingRequests() throws Exception {
        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/1/confirmar")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/1/rechazar")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/recepcion/peluqueros")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/1/asignacion")
                        .header("Authorization", basicAuthorization("tutor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "groomerId": 1,
                                  "location": "EN_INSTALACIONES",
                                  "date": "2026-11-25",
                                  "time": "10:30"
                                }
                                """))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/1/reprogramacion")
                        .header("Authorization", basicAuthorization("tutor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-30", "time": "10:30"}
                                """))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/1/cancelacion")
                        .header("Authorization", basicAuthorization("tutor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "Cambio de planes"}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void receptionListsAndFiltersInternalAndB2bRequestsWithinItsServiceCenter() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000111", "CLIENTE", "Guardería B2B pruebas");
        long otherProviderId = createCenter("B00000112", "PROPIA", "Otro centro de peluquería");
        long internalTutorId = createTutor(ownCenterId, "GROOM-INT-01");
        long internalDogId = createDog(ownCenterId, internalTutorId, "Luna Grooming");
        long b2bDogId = createDog(clientCenterId, null, "Nube B2B");
        long otherDogId = createDog(otherProviderId, null, "Fuera de ámbito");
        long ownServiceId = createService(ownCenterId, "Baño y secado");
        long otherServiceId = createService(otherProviderId, "Corte");

        long internalRequestId = createRequest(
                ownCenterId, internalDogId, ownServiceId, REQUEST_DATE, "SOLICITADA", "Observación interna"
        );
        createRequest(
                clientCenterId, b2bDogId, ownServiceId, REQUEST_DATE.plusDays(1), "CONFIRMADA", null
        );
        long foreignRequestId = createRequest(
                otherProviderId, otherDogId, otherServiceId, REQUEST_DATE, "SOLICITADA", null
        );

        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria")
                        .queryParam("from", REQUEST_DATE.toString())
                        .queryParam("to", REQUEST_DATE.plusDays(1).toString())
                        .queryParam("centerId", Long.toString(otherProviderId))
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].origin").value("B2B"))
                .andExpect(jsonPath("$.items[0].dogId").value(b2bDogId))
                .andExpect(jsonPath("$.items[0].customerName").value("Guardería B2B pruebas"))
                .andExpect(jsonPath("$.items[0].serviceNames[0]").value("Baño y secado"))
                .andExpect(jsonPath("$.items[1].id").value(internalRequestId))
                .andExpect(jsonPath("$.items[1].dogId").value(internalDogId))
                .andExpect(jsonPath("$.items[1].origin").value("INTERNA"))
                .andExpect(jsonPath("$.items[1].customerName").value("Tutor GROOM-INT-01"));

        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria")
                        .queryParam("origin", "B2B")
                        .queryParam("status", "CONFIRMADA")
                        .queryParam("from", REQUEST_DATE.plusDays(1).toString())
                        .queryParam("to", REQUEST_DATE.plusDays(1).toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].origin").value("B2B"))
                .andExpect(jsonPath("$.items[0].status").value("CONFIRMADA"));

        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria/{id}", foreignRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());
    }

    @Test
    void detailReturnsOnlyRequestedFieldsAndHidesIncompleteLegacyRequests() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long tutorId = createTutor(ownCenterId, "GROOM-INT-02");
        long dogId = createDog(ownCenterId, tutorId, "Toby detalle");
        long serviceId = createService(ownCenterId, "Deslanado");
        long requestId = createRequest(
                ownCenterId, dogId, serviceId, REQUEST_DATE, "SOLICITADA", "Revisar disponibilidad"
        );
        long incompleteRequestId = createIncompleteLegacyRequest(ownCenterId, REQUEST_DATE);

        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria/{id}", requestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogId").value(dogId))
                .andExpect(jsonPath("$.dogName").value("Toby detalle"))
                .andExpect(jsonPath("$.customerName").value("Tutor GROOM-INT-02"))
                .andExpect(jsonPath("$.serviceNames[0]").value("Deslanado"))
                .andExpect(jsonPath("$.requestedTime").value("10:30:00"))
                .andExpect(jsonPath("$.notes").value("Revisar disponibilidad"))
                .andExpect(jsonPath("$.origin").value("INTERNA"))
                .andExpect(jsonPath("$.modality").doesNotExist())
                .andExpect(jsonPath("$.peluquero").doesNotExist());

        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria/{id}", incompleteRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());
    }

    @Test
    void receptionCanConfirmAndRejectOnlyVisiblePendingRequests() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000114", "CLIENTE", "Guardería B2B acción");
        long otherProviderId = createCenter("B00000115", "PROPIA", "Centro ajeno acción");
        long tutorId = createTutor(ownCenterId, "GROOM-ACT-01");
        long internalDogId = createDog(ownCenterId, tutorId, "Perro a confirmar");
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B a rechazar");
        long externalDogId = createDog(otherProviderId, null, "Perro centro ajeno");
        long serviceId = createService(ownCenterId, "Servicio decisión");
        long otherServiceId = createService(otherProviderId, "Servicio externo decisión");
        long internalRequestId = createRequest(
                ownCenterId, internalDogId, serviceId, REQUEST_DATE, "SOLICITADA", "Observación conservada"
        );
        long b2bRequestId = createRequest(
                clientCenterId, b2bDogId, serviceId, REQUEST_DATE, "SOLICITADA", "Nota B2B conservada"
        );
        long foreignRequestId = createRequest(
                otherProviderId, externalDogId, otherServiceId, REQUEST_DATE, "SOLICITADA", "No accesible"
        );
        long appointmentCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );
        long requestCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );

        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/confirmar", internalRequestId)
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"estado":"RECHAZADA","perro_id":999999,"centro_id":999999}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.notes").value("Observación conservada"));

        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/confirmar", b2bRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMING_REQUEST_NOT_PENDING"));

        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/rechazar", b2bRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECHAZADA"))
                .andExpect(jsonPath("$.notes").value("Nota B2B conservada"));

        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/rechazar", internalRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMING_REQUEST_NOT_PENDING"));

        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/confirmar", foreignRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());

        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        internalRequestId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "RECHAZADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        b2bRequestId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "Observación conservada",
                this.jdbcTemplate.queryForObject(
                        "SELECT notas FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        internalRequestId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                requestCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
    }

    @Test
    void b2bRequestCreatesLinkedAppointmentAndConfirmsAtomically() throws Exception {
        long providerCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000150", "CLIENTE", "Guardería cita atómica");
        long foreignProviderCenterId = createCenter("B00000151", "PROPIA", "Centro ajeno cita atómica");
        createClientUser(clientCenterId, "client-appointment-atomic");
        long clientDogId = createDog(clientCenterId, null, "Perro cita atómica");
        long clientServiceId = createService(providerCenterId, "Baño cita atómica");
        long secondClientServiceId = createService(providerCenterId, "Corte cita atómica");
        long inactiveServiceId = createService(providerCenterId, "Servicio inactivo cita atómica");
        long foreignServiceId = createService(foreignProviderCenterId, "Servicio ajeno cita atómica");
        long requestId = createRequest(
                clientCenterId, clientDogId, clientServiceId, REQUEST_DATE, "SOLICITADA", "Observaciones origen"
        );
        this.jdbcTemplate.update(
                "INSERT INTO solicitud_peluqueria_servicio (solicitud_id, servicio_id) VALUES (?, ?)",
                requestId,
                secondClientServiceId
        );
        long foreignRequestId = createRequest(
                clientCenterId, clientDogId, foreignServiceId, REQUEST_DATE, "SOLICITADA", "Servicio ajeno"
        );
        long inactiveRequestId = createRequest(
                clientCenterId, clientDogId, inactiveServiceId, REQUEST_DATE, "SOLICITADA", "Servicio inactivo"
        );
        this.jdbcTemplate.update(
                "UPDATE servicio_peluqueria SET activo = FALSE WHERE id = ?",
                inactiveServiceId
        );
        long appointmentCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );

        this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/confirmar", requestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isConflict());
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/desde-solicitud/{requestId}", foreignRequestId)
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-10","time":"10:30","notes":"Cita"}
                                """))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/desde-solicitud/{requestId}",
                                inactiveRequestId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-10","time":"10:30","notes":"Cita"}
                                """))
                .andExpect(status().isNotFound());
        org.junit.jupiter.api.Assertions.assertEquals(
                "SOLICITADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        inactiveRequestId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/desde-solicitud/{requestId}", requestId)
                        .header("Authorization", basicAuthorization("tutor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-10","time":"10:30","notes":"Cita"}
                                """))
                .andExpect(status().isForbidden());

        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/desde-solicitud/{requestId}", requestId)
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-10","time":"10:30","notes":"Observaciones de cita"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dogName").value("Perro cita atómica"))
                .andExpect(jsonPath("$.customerName").value("Guardería cita atómica"))
                .andExpect(jsonPath("$.serviceNames.length()").value(2))
                .andExpect(jsonPath("$.date").value("2026-12-10"))
                .andExpect(jsonPath("$.time").value("10:30:00"))
                .andExpect(jsonPath("$.durationMinutes").value(120))
                .andExpect(jsonPath("$.location").value(nullValue()))
                .andExpect(jsonPath("$.groomerId").value(nullValue()))
                .andExpect(jsonPath("$.status").value("PENDIENTE_ASIGNACION"))
                .andExpect(jsonPath("$.origin").value("B2B"));

        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        requestId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                1L,
                this.jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM cita_peluqueria WHERE solicitud_id = ? AND perro_id = ?",
                        Long.class,
                        requestId,
                        clientDogId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentCountBefore + 1,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", requestId)
                        .header("Authorization", basicAuthorization("client-appointment-atomic")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.appointments.length()").value(1))
                .andExpect(jsonPath("$.appointments[0].date").value("2026-12-10"))
                .andExpect(jsonPath("$.appointments[0].time").value("10:30:00"))
                .andExpect(jsonPath("$.appointments[0].status").value("PENDIENTE_ASIGNACION"));
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria/desde-solicitud/{requestId}", requestId)
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"2026-12-11","time":"11:30"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void requestsNotPendingCannotBeConfirmedOrRejected() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long dogId = createDog(ownCenterId, createTutor(ownCenterId, "GROOM-ACT-02"), "Perro no pendiente");
        long serviceId = createService(ownCenterId, "Servicio no pendiente");
        for (String requestStatus : new String[]{"CONFIRMADA", "COMPLETADA", "CANCELADA"}) {
            long requestId = createRequest(
                    ownCenterId, dogId, serviceId, REQUEST_DATE, requestStatus, null
            );
            this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/confirmar", requestId)
                            .header("Authorization", basicAuthorization("recepcionista")))
                    .andExpect(status().isConflict());
            this.mockMvc.perform(post("/api/recepcion/solicitudes-peluqueria/{id}/rechazar", requestId)
                            .header("Authorization", basicAuthorization("recepcionista")))
                    .andExpect(status().isConflict());
        }
    }

    @Test
    void dateRangeAndEnumFiltersAreValidated() throws Exception {
        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria")
                        .queryParam("from", REQUEST_DATE.plusDays(1).toString())
                        .queryParam("to", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria")
                        .queryParam("origin", "NO_EXISTE")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filtersWithoutMatchesReturnAnEmptyPage() throws Exception {
        this.mockMvc.perform(get("/api/recepcion/solicitudes-peluqueria")
                        .queryParam("from", "2099-12-30")
                        .queryParam("to", "2099-12-31")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void receptionListsAndOpensPersistedGroomingAppointments() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long tutorId = createTutor(ownCenterId, "GROOM-APT-01");
        long dogId = createDog(ownCenterId, tutorId, "Cita real");
        long serviceId = createService(ownCenterId, "Corte real");
        long groomerId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = 'recepcionista'",
                Long.class
        );
        long appointmentId = createAppointment(
                dogId,
                groomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 10, 30),
                "CONFIRMADA"
        );

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(appointmentId));

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria")
                        .queryParam("from", REQUEST_DATE.toString())
                        .queryParam("to", REQUEST_DATE.toString())
                        .queryParam("status", "CONFIRMADA")
                        .queryParam("centerId", "999999")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(appointmentId))
                .andExpect(jsonPath("$.items[0].dogName").value("Cita real"))
                .andExpect(jsonPath("$.items[0].serviceNames[0]").value("Corte real"))
                .andExpect(jsonPath("$.items[0].date").value("2026-11-25"))
                .andExpect(jsonPath("$.items[0].time").value("10:30:00"))
                .andExpect(jsonPath("$.items[0].origin").value("INTERNA"))
                .andExpect(jsonPath("$.items[0].status").value("CONFIRMADA"));

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/{id}", appointmentId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointmentId))
                .andExpect(jsonPath("$.dogName").value("Cita real"))
                .andExpect(jsonPath("$.serviceNames[0]").value("Corte real"));
    }

    @Test
    void receptionCreatesInternalAppointmentWithoutAssigningGroomerOrLocation() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long tutorId = createTutor(ownCenterId, "GROOM-CREATE-01");
        long dogId = createDog(ownCenterId, tutorId, "Perro cita nueva");
        long serviceId = createService(ownCenterId, "Servicio cita nueva");
        long receptionistId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = 'recepcionista'",
                Long.class
        );
        long reservationsBefore = this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reserva", Long.class);
        long requestsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );
        String requestBody = """
                {
                  "dogId": %d,
                  "serviceId": %d,
                  "date": "2099-12-30",
                  "time": "10:30",
                  "notes": "Revisar el cepillado",
                  "status": "CONFIRMADA",
                  "centerId": 999999,
                  "receptionistId": 999999
                }
                """.formatted(dogId, serviceId);

        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.dogName").value("Perro cita nueva"))
                .andExpect(jsonPath("$.serviceNames[0]").value("Servicio cita nueva"))
                .andExpect(jsonPath("$.date").value("2099-12-30"))
                .andExpect(jsonPath("$.time").value("10:30:00"))
                .andExpect(jsonPath("$.durationMinutes").value(60))
                .andExpect(jsonPath("$.location").value(nullValue()))
                .andExpect(jsonPath("$.status").value("PENDIENTE_ASIGNACION"))
                .andExpect(jsonPath("$.notes").value("Revisar el cepillado"));

        Long createdAppointmentId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM cita_peluqueria WHERE perro_id = ? AND inicio = ?",
                Long.class,
                dogId,
                LocalDateTime.of(2099, 12, 30, 10, 30)
        );
        org.junit.jupiter.api.Assertions.assertNotNull(createdAppointmentId);
        org.junit.jupiter.api.Assertions.assertEquals(
                receptionistId,
                this.jdbcTemplate.queryForObject(
                        "SELECT creado_por_usuario_id FROM cita_peluqueria WHERE id = ?",
                        Long.class,
                        createdAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertNull(this.jdbcTemplate.queryForObject(
                "SELECT peluquero_id FROM cita_peluqueria WHERE id = ?",
                Long.class,
                createdAppointmentId
        ));
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/{id}", createdAppointmentId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDIENTE_ASIGNACION"))
                .andExpect(jsonPath("$.notes").value("Revisar el cepillado"));
        org.junit.jupiter.api.Assertions.assertEquals(
                reservationsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reserva", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                requestsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
    }

    @Test
    void groomingAppointmentOptionsAndCreationRejectExternalDogsAndInactiveServices() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000114", "CLIENTE", "Guardería externa cita");
        long otherOwnCenterId = createCenter("B00000115", "PROPIA", "Otra guardería cita");
        long ownDogId = createDog(ownCenterId, createTutor(ownCenterId, "GROOM-CREATE-02"), "Perro interno selector");
        long externalDogId = createDog(clientCenterId, null, "Perro B2B no selector");
        long foreignDogId = createDog(otherOwnCenterId, null, "Perro de otro centro");
        long serviceId = createService(ownCenterId, "Servicio activo selector");
        long inactiveServiceId = createService(ownCenterId, "Servicio inactivo selector");
        this.jdbcTemplate.update("UPDATE servicio_peluqueria SET activo = FALSE WHERE id = ?", inactiveServiceId);

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/perros")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[?(@.id == " + ownDogId + ")]").exists())
                .andExpect(jsonPath("$.items[?(@.id == " + externalDogId + ")]").doesNotExist())
                .andExpect(jsonPath("$.items[?(@.id == " + foreignDogId + ")]").doesNotExist());
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/servicios")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + serviceId + ")]").exists())
                .andExpect(jsonPath("$[?(@.id == " + inactiveServiceId + ")]").doesNotExist());

        String externalDogRequest = """
                {"dogId": %d, "serviceId": %d, "date": "2099-12-30", "time": "10:30"}
                """.formatted(externalDogId, serviceId);
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalDogRequest))
                .andExpect(status().isNotFound());

        String foreignDogRequest = """
                {"dogId": %d, "serviceId": %d, "date": "2099-12-30", "time": "10:30"}
                """.formatted(foreignDogId, serviceId);
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(foreignDogRequest))
                .andExpect(status().isNotFound());

        String inactiveServiceRequest = """
                {"dogId": %d, "serviceId": %d, "date": "2099-12-30", "time": "10:30"}
                """.formatted(ownDogId, inactiveServiceId);
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactiveServiceRequest))
                .andExpect(status().isNotFound());
    }

    @Test
    void receptionListsOwnGroomersAndReadsTheirDailyAgendaAndDetails() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000116", "CLIENTE", "Guardería B2B agenda");
        long otherCenterId = createCenter("B00000117", "PROPIA", "Otro centro peluquería agenda");
        long ownGroomerId = createGroomer(ownCenterId, "agenda-groomer-a", "Ada", "Peluquera");
        long emptyGroomerId = createGroomer(ownCenterId, "agenda-groomer-empty", "Eva", "Sin citas");
        long inactiveGroomerId = createGroomer(ownCenterId, "agenda-groomer-inactive", "Ines", "Inactiva");
        long foreignGroomerId = createGroomer(otherCenterId, "agenda-groomer-foreign", "Noa", "Ajena");
        this.jdbcTemplate.update("UPDATE usuarios SET activo = FALSE WHERE id = ?", inactiveGroomerId);
        long internalDogId = createDog(
                ownCenterId,
                createTutor(ownCenterId, "GROOM-AGENDA-01"),
                "Perro interno agenda"
        );
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B agenda");
        long serviceId = createService(ownCenterId, "Servicio agenda");
        long foreignDogId = createDog(otherCenterId, null, "Perro otro centro agenda");
        long foreignServiceId = createService(otherCenterId, "Servicio otro centro agenda");
        long internalAppointmentId = createAppointment(
                internalDogId,
                ownGroomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 9, 0),
                "CONFIRMADA"
        );
        long b2bAppointmentId = createAppointment(
                b2bDogId,
                ownGroomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 11, 30),
                "COMPLETADA"
        );
        long foreignAppointmentId = createAppointment(
                foreignDogId,
                foreignGroomerId,
                foreignServiceId,
                LocalDateTime.of(2026, 11, 25, 14, 0),
                "CONFIRMADA"
        );
        createAppointment(
                internalDogId,
                ownGroomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 12, 0),
                "CANCELADA"
        );
        createUnassignedAppointment(
                internalDogId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 13, 0)
        );
        long appointmentsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );
        long requestsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );

        this.mockMvc.perform(get("/api/recepcion/peluqueros")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + ownGroomerId + ")]").exists())
                .andExpect(jsonPath("$[?(@.id == " + emptyGroomerId + ")]").exists())
                .andExpect(jsonPath("$[?(@.id == " + inactiveGroomerId + ")]").doesNotExist())
                .andExpect(jsonPath("$[?(@.id == " + foreignGroomerId + ")]").doesNotExist());

        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", ownGroomerId)
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.groomerId").value(ownGroomerId))
                .andExpect(jsonPath("$.groomerName").value("Ada Peluquera"))
                .andExpect(jsonPath("$.date").value("2026-11-25"))
                .andExpect(jsonPath("$.appointments.length()").value(3))
                .andExpect(jsonPath("$.appointments[0].id").value(internalAppointmentId))
                .andExpect(jsonPath("$.appointments[0].origin").value("INTERNA"))
                .andExpect(jsonPath("$.appointments[0].status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.appointments[1].id").value(b2bAppointmentId))
                .andExpect(jsonPath("$.appointments[1].origin").value("B2B"))
                .andExpect(jsonPath("$.appointments[1].customerName").value("Guardería B2B agenda"))
                .andExpect(jsonPath("$.appointments[1].status").value("COMPLETADA"))
                .andExpect(jsonPath("$.appointments[2].status").value("CANCELADA"));

        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", emptyGroomerId)
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointments.length()").value(0));

        this.mockMvc.perform(get(
                                "/api/recepcion/peluqueros/{groomerId}/agenda/{appointmentId}",
                                ownGroomerId,
                                b2bAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogName").value("Perro B2B agenda"))
                .andExpect(jsonPath("$.customerName").value("Guardería B2B agenda"))
                .andExpect(jsonPath("$.serviceNames[0]").value("Servicio agenda"));

        this.mockMvc.perform(get(
                                "/api/recepcion/peluqueros/{groomerId}/agenda/{appointmentId}",
                                ownGroomerId,
                                internalAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogName").value("Perro interno agenda"))
                .andExpect(jsonPath("$.customerName").value("Tutor GROOM-AGENDA-01"));

        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", foreignGroomerId)
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/recepcion/peluqueros/{groomerId}/agenda/{appointmentId}",
                                foreignGroomerId,
                                internalAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/recepcion/peluqueros/{groomerId}/agenda/{appointmentId}",
                                ownGroomerId,
                                foreignAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/recepcion/peluqueros/{groomerId}/agenda/{appointmentId}",
                                ownGroomerId,
                                internalAppointmentId
                        )
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", ownGroomerId)
                        .queryParam("date", "invalid-date")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isBadRequest());

        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                requestsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
    }

    @Test
    void groomerAgendaRejectsUnassignedAppointmentsAndMissingDate() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long groomerId = createGroomer(ownCenterId, "agenda-groomer-validation", "Mia", "Agenda");
        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", groomerId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void clientGroomingCatalogAndRequestCreationStayWithinClientAndProviderScope() throws Exception {
        LocalDate proposedDate = LocalDate.now(ZoneId.of("Europe/Madrid")).plusDays(3);
        long providerCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000143", "CLIENTE", "Guardería cliente catálogo");
        long foreignClientCenterId = createCenter("B00000144", "CLIENTE", "Otra guardería cliente");
        long internalCenterId = createCenter("B00000145", "PROPIA", "Centro interno ajeno");
        long clientUserId = createClientUser(clientCenterId, "client-grooming-a");
        createClientUser(foreignClientCenterId, "client-grooming-b");
        createClientUser(internalCenterId, "client-grooming-internal");
        createDog(internalCenterId, null, "Perro base para identidad");
        long ownDogId = createDog(clientCenterId, null, "Rizo catálogo cliente");
        long foreignDogId = createDog(foreignClientCenterId, null, "Perro otra guardería");
        createService(providerCenterId, "Servicio base para identidad");
        long activeServiceId = createService(providerCenterId, "Baño B2B catálogo");
        long inactiveServiceId = createService(providerCenterId, "Servicio dado de baja B2B");
        this.jdbcTemplate.update(
                "UPDATE servicio_peluqueria SET activo = FALSE WHERE id = ?",
                inactiveServiceId
        );
        long requestCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );
        long appointmentCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );

        this.mockMvc.perform(get("/api/guarderia-cliente/servicios")
                        .header("Authorization", basicAuthorization("client-grooming-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + activeServiceId + ")].name").value("Baño B2B catálogo"))
                .andExpect(jsonPath("$[?(@.id==" + activeServiceId + ")].price").value(35.0));
        this.mockMvc.perform(get("/api/guarderia-cliente/servicios/{id}", activeServiceId)
                        .header("Authorization", basicAuthorization("client-grooming-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Baño B2B catálogo"))
                .andExpect(jsonPath("$.price").value(35.0));
        this.mockMvc.perform(get("/api/guarderia-cliente/servicios/{id}", inactiveServiceId)
                        .header("Authorization", basicAuthorization("client-grooming-a")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/guarderia-cliente/perros")
                        .header("Authorization", basicAuthorization("client-grooming-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(ownDogId));

        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-grooming-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "serviceId": %d,
                                  "dogId": %d,
                                  "date": "%s",
                                  "time": "10:30",
                                  "notes": "  Cepillado previo suave  ",
                                  "status": "COMPLETADA",
                                  "centerId": %d
                                }
                                """.formatted(
                                        activeServiceId,
                                        ownDogId,
                                        proposedDate,
                                        providerCenterId
                                )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.dogName").value("Rizo catálogo cliente"))
                .andExpect(jsonPath("$.customerName").value("Guardería cliente catálogo"))
                .andExpect(jsonPath("$.serviceNames[0]").value("Baño B2B catálogo"))
                .andExpect(jsonPath("$.requestedDate").value(proposedDate.toString()))
                .andExpect(jsonPath("$.requestedTime").value("10:30:00"))
                .andExpect(jsonPath("$.status").value("SOLICITADA"))
                .andExpect(jsonPath("$.origin").value("B2B"))
                .andExpect(jsonPath("$.notes").value("Cepillado previo suave"));

        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-grooming-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceId": %d, "dogId": %d, "date": "%s"}
                                """.formatted(
                                        activeServiceId,
                                        ownDogId,
                                        proposedDate.plusDays(1)
                                )))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestedTime").isEmpty())
                .andExpect(jsonPath("$.status").value("SOLICITADA"));

        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-grooming-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\": " + inactiveServiceId
                                + ", \"dogId\": " + ownDogId
                                + ", \"date\": \"" + proposedDate.plusDays(2) + "\"}"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-grooming-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\": " + activeServiceId
                                + ", \"dogId\": " + foreignDogId
                                + ", \"date\": \"" + REQUEST_DATE.plusDays(5) + "\"}"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-grooming-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\": " + activeServiceId
                                + ", \"dogId\": " + ownDogId
                                + ", \"date\": \"2020-01-01\"}"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("DATE_NOT_ALLOWED"));
        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-grooming-internal"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\": " + activeServiceId
                                + ", \"dogId\": " + ownDogId
                                + ", \"date\": \"" + REQUEST_DATE.plusDays(5) + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED"));
        this.mockMvc.perform(post("/api/guarderia-cliente/solicitudes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\": " + activeServiceId
                                + ", \"dogId\": " + ownDogId
                                + ", \"date\": \"" + REQUEST_DATE.plusDays(5) + "\"}"))
                .andExpect(status().isUnauthorized());

        org.junit.jupiter.api.Assertions.assertEquals(
                requestCountBefore + 2,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
    }

    @Test
    void clientGroomingRequestsAreReadOnlyAndIsolatedByAuthenticatedCenter() throws Exception {
        long providerCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000146", "CLIENTE", "Guardería cliente solicitudes");
        long foreignClientCenterId = createCenter("B00000147", "CLIENTE", "Otra guardería solicitudes");
        long internalCenterId = createCenter("B00000148", "PROPIA", "Guardería interna solicitudes");
        long emptyClientCenterId = createCenter("B00000149", "CLIENTE", "Guardería cliente sin solicitudes");
        createClientUser(clientCenterId, "client-requests-a");
        createClientUser(foreignClientCenterId, "client-requests-b");
        createClientUser(internalCenterId, "client-requests-internal");
        createClientUser(emptyClientCenterId, "client-requests-empty");

        long clientDogId = createDog(clientCenterId, null, "Rizo solicitudes");
        long foreignDogId = createDog(foreignClientCenterId, null, "Perro ajeno solicitudes");
        long internalDogId = createDog(internalCenterId, null, "Perro interno solicitudes");
        long serviceId = createService(providerCenterId, "Baño solicitudes");
        long pendingRequestId = createRequest(
                clientCenterId, clientDogId, serviceId, REQUEST_DATE, "SOLICITADA", "Pendiente propio"
        );
        long confirmedRequestId = createRequest(
                clientCenterId, clientDogId, serviceId, REQUEST_DATE.plusDays(1), "CONFIRMADA", "Aceptada propia"
        );
        long rejectedRequestId = createRequest(
                clientCenterId, clientDogId, serviceId, REQUEST_DATE.plusDays(2), "RECHAZADA", "Rechazada propia"
        );
        long foreignRequestId = createRequest(
                foreignClientCenterId, foreignDogId, serviceId, REQUEST_DATE, "CONFIRMADA", "Solicitud ajena"
        );
        long internalRequestId = createRequest(
                internalCenterId, internalDogId, serviceId, REQUEST_DATE, "SOLICITADA", "Solicitud interna"
        );
        long groomerId = createGroomer(providerCenterId, "client-requests-groomer", "Ada", "Peluquera");
        long laterAppointmentId = createAppointment(
                clientDogId,
                groomerId,
                confirmedRequestId,
                serviceId,
                REQUEST_DATE.plusDays(3).atTime(12, 0),
                "COMPLETADA"
        );
        long earlierAppointmentId = createAppointment(
                clientDogId,
                groomerId,
                confirmedRequestId,
                serviceId,
                REQUEST_DATE.plusDays(3).atTime(10, 0),
                "CONFIRMADA"
        );
        this.jdbcTemplate.update(
                "UPDATE solicitud_peluqueria SET creada_en = ? WHERE id = ?",
                LocalDateTime.of(2026, 11, 24, 9, 0),
                pendingRequestId
        );
        this.jdbcTemplate.update(
                "UPDATE solicitud_peluqueria SET creada_en = ? WHERE id = ?",
                LocalDateTime.of(2026, 11, 26, 9, 0),
                confirmedRequestId
        );
        this.jdbcTemplate.update(
                "UPDATE solicitud_peluqueria SET creada_en = ? WHERE id = ?",
                LocalDateTime.of(2026, 11, 28, 9, 0),
                rejectedRequestId
        );
        long requestCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );
        long appointmentCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );

        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-requests-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(rejectedRequestId))
                .andExpect(jsonPath("$[0].dogId").value(clientDogId))
                .andExpect(jsonPath("$[0].dogName").value("Rizo solicitudes"))
                .andExpect(jsonPath("$[0].serviceNames[0]").value("Baño solicitudes"))
                .andExpect(jsonPath("$[0].servicePrices[0].serviceName").value("Baño solicitudes"))
                .andExpect(jsonPath("$[0].servicePrices[0].price").value(35.0))
                .andExpect(jsonPath("$[0].status").value("RECHAZADA"))
                .andExpect(jsonPath("$[0].appointmentCreated").value(false))
                .andExpect(jsonPath("$[0].location").value(nullValue()))
                .andExpect(jsonPath("$[1].id").value(confirmedRequestId))
                .andExpect(jsonPath("$[1].dogId").value(clientDogId))
                .andExpect(jsonPath("$[1].status").value("CONFIRMADA"))
                .andExpect(jsonPath("$[1].appointmentCreated").value(true))
                .andExpect(jsonPath("$[1].location").value("EN_INSTALACIONES"))
                .andExpect(jsonPath("$[2].id").value(pendingRequestId))
                .andExpect(jsonPath("$[2].dogId").value(clientDogId))
                .andExpect(jsonPath("$[2].status").value("SOLICITADA"));

        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", confirmedRequestId)
                        .header("Authorization", basicAuthorization("client-requests-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(confirmedRequestId))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.dogId").value(clientDogId))
                .andExpect(jsonPath("$.servicePrices[0].price").value(35.0))
                .andExpect(jsonPath("$.location").value("EN_INSTALACIONES"))
                .andExpect(jsonPath("$.requestedDate").value(REQUEST_DATE.plusDays(1).toString()))
                .andExpect(jsonPath("$.requestedTime").value("10:30:00"))
                .andExpect(jsonPath("$.notes").value("Aceptada propia"))
                .andExpect(jsonPath("$.appointments.length()").value(2))
                .andExpect(jsonPath("$.appointments[0].date").value(REQUEST_DATE.plusDays(3).toString()))
                .andExpect(jsonPath("$.appointments[0].time").value("10:00:00"))
                .andExpect(jsonPath("$.appointments[0].status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.appointments[1].time").value("12:00:00"))
                .andExpect(jsonPath("$.appointments[1].status").value("COMPLETADA"))
                .andExpect(jsonPath("$.appointments[0].groomerName").doesNotExist())
                .andExpect(jsonPath("$.appointments[0].location").value("EN_INSTALACIONES"))
                .andExpect(jsonPath("$.customerCenterId").doesNotExist())
                .andExpect(jsonPath("$.rejectionReason").doesNotExist());

        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", pendingRequestId)
                        .header("Authorization", basicAuthorization("client-requests-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SOLICITADA"))
                .andExpect(jsonPath("$.appointments.length()").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", rejectedRequestId)
                        .header("Authorization", basicAuthorization("client-requests-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECHAZADA"));
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", internalRequestId)
                        .header("Authorization", basicAuthorization("client-requests-a")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", confirmedRequestId)
                        .header("Authorization", basicAuthorization("client-requests-b")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", confirmedRequestId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/{id}", confirmedRequestId))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes/0")
                        .header("Authorization", basicAuthorization("client-requests-a")))
                .andExpect(status().isBadRequest());

        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-requests-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(foreignRequestId));
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-requests-empty")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/solicitudes")
                        .header("Authorization", basicAuthorization("client-requests-internal")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED"));

        org.junit.jupiter.api.Assertions.assertEquals(
                requestCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        confirmedRequestId
                )
        );
        org.junit.jupiter.api.Assertions.assertNotEquals(earlierAppointmentId, laterAppointmentId);
    }

    @Test
    void groomerReadsOnlyOwnConfirmedServicesForSelectedDay() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000127", "CLIENTE", "Guardería B2B autoservicio");
        long foreignCenterId = createCenter("B00000128", "PROPIA", "Centro ajeno autoservicio");
        long ownGroomerId = createGroomer(ownCenterId, "self-groomer", "Ada", "Peluquera");
        long otherGroomerId = createGroomer(ownCenterId, "self-groomer-other", "Noa", "Peluquera");
        createGroomer(clientCenterId, "self-groomer-unconfigured", "Eva", "Sin vínculo interno");
        long foreignGroomerId = createGroomer(
                foreignCenterId,
                "self-groomer-foreign",
                "Mia",
                "Otro centro"
        );
        createGroomer(ownCenterId, "self-groomer-empty", "Leo", "Sin servicios");
        long tutorId = createTutor(ownCenterId, "GROOM-SELF-01");
        long internalDogId = createDog(ownCenterId, tutorId, "Perro interno propio");
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B propio");
        long foreignDogId = createDog(foreignCenterId, null, "Perro de otro centro");
        long ownServiceId = createService(ownCenterId, "Servicio propio");
        long foreignServiceId = createService(foreignCenterId, "Servicio de otro centro");
        long b2bRequestId = createRequest(
                clientCenterId,
                b2bDogId,
                ownServiceId,
                REQUEST_DATE,
                "CONFIRMADA",
                "Observaciones B2B"
        );

        long internalAppointmentId = createAppointment(
                internalDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(9, 0),
                "CONFIRMADA"
        );
        this.jdbcTemplate.update(
                "UPDATE cita_peluqueria SET observaciones = ? WHERE id = ?",
                "Preparar equipo interno",
                internalAppointmentId
        );
        long b2bAppointmentId = createAppointment(
                b2bDogId,
                ownGroomerId,
                b2bRequestId,
                ownServiceId,
                REQUEST_DATE.atTime(10, 0),
                "CONFIRMADA"
        );
        long requestedAppointmentId = createAppointment(
                internalDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(11, 0),
                "SOLICITADA"
        );
        long completedAppointmentId = createAppointment(
                internalDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(12, 0),
                "COMPLETADA"
        );
        createAppointment(
                internalDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(13, 0),
                "CANCELADA"
        );
        createUnassignedAppointment(internalDogId, ownServiceId, REQUEST_DATE.atTime(14, 0));
        createAppointment(
                internalDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.plusDays(1).atTime(9, 0),
                "CONFIRMADA"
        );
        long otherGroomerAppointmentId = createAppointment(
                internalDogId,
                otherGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(8, 0),
                "CONFIRMADA"
        );
        long foreignAppointmentId = createAppointment(
                foreignDogId,
                foreignGroomerId,
                foreignServiceId,
                REQUEST_DATE.atTime(8, 30),
                "CONFIRMADA"
        );
        long foreignDogAssignedToOwnGroomerId = createAppointment(
                foreignDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(8, 45),
                "CONFIRMADA"
        );
        long appointmentsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );
        long requestsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );

        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", REQUEST_DATE.toString())
                        .queryParam("groomerId", String.valueOf(otherGroomerId))
                        .queryParam("centerId", String.valueOf(foreignCenterId))
                        .queryParam("status", "COMPLETADA")
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].id").value(internalAppointmentId))
                .andExpect(jsonPath("$[0].origin").value("INTERNA"))
                .andExpect(jsonPath("$[0].status").value("CONFIRMADA"))
                .andExpect(jsonPath("$[0].serviceNames[0]").value("Servicio propio"))
                .andExpect(jsonPath("$[1].id").value(b2bAppointmentId))
                .andExpect(jsonPath("$[1].origin").value("B2B"))
                .andExpect(jsonPath("$[1].customerCenterName").value("Guardería B2B autoservicio"))
                .andExpect(jsonPath("$[2].id").value(completedAppointmentId))
                .andExpect(jsonPath("$[2].status").value("COMPLETADA"));

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}", internalAppointmentId)
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogName").value("Perro interno propio"))
                .andExpect(jsonPath("$.tutorName").value("Tutor GROOM-SELF-01"))
                .andExpect(jsonPath("$.customerCenterName").isEmpty())
                .andExpect(jsonPath("$.notes").value("Preparar equipo interno"));

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}", b2bAppointmentId)
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tutorName").isEmpty())
                .andExpect(jsonPath("$.customerCenterName").value("Guardería B2B autoservicio"))
                .andExpect(jsonPath("$.notes").value("Observaciones B2B"));

        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("self-groomer-empty")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}", otherGroomerAppointmentId)
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}", foreignAppointmentId)
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/peluquero/servicios/{id}",
                                foreignDogAssignedToOwnGroomerId
                        )
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", "invalid-date")
                        .header("Authorization", basicAuthorization("self-groomer")))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", REQUEST_DATE.toString()))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("self-groomer-unconfigured")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMER_ACCOUNT_NOT_CONFIGURED"));
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}", internalAppointmentId)
                        .header("Authorization", basicAuthorization("self-groomer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed());

        org.junit.jupiter.api.Assertions.assertEquals(
                "SOLICITADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        requestedAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                requestsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
    }

    @Test
    void groomerCompletesOwnInternalAndB2bServicesWithOptionalObservations() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000141", "CLIENTE", "Guardería B2B finalización");
        long groomerId = createGroomer(ownCenterId, "completion-groomer", "Ada", "Peluquera");
        long tutorId = createTutor(ownCenterId, "GROOM-COMPLETE-01");
        long internalDogId = createDog(ownCenterId, tutorId, "Perro a finalizar");
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B a finalizar");
        long serviceId = createService(ownCenterId, "Servicio finalización");
        long b2bRequestId = createRequest(
                clientCenterId,
                b2bDogId,
                serviceId,
                REQUEST_DATE,
                "CONFIRMADA",
                "Nota de solicitud que no se reutiliza"
        );
        long internalAppointmentId = createAppointment(
                internalDogId, groomerId, serviceId, REQUEST_DATE.atTime(9, 0), "CONFIRMADA"
        );
        long b2bAppointmentId = createAppointment(
                b2bDogId, groomerId, b2bRequestId, serviceId, REQUEST_DATE.atTime(10, 0), "CONFIRMADA"
        );
        long previousAppointmentId = createAppointment(
                internalDogId, groomerId, serviceId, REQUEST_DATE.minusDays(1).atTime(9, 0), "COMPLETADA"
        );
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria_realizado
                    (cita_id, peluquero_id, realizado_en, observaciones)
                VALUES (?, ?, CURRENT_TIMESTAMP, ?)
                """, previousAppointmentId, groomerId, "Cepillado suave recomendado");
        long reservationCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM reserva",
                Long.class
        );
        long incidentCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM incidencia",
                Long.class
        );
        long requestCountBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria",
                Long.class
        );

        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", internalAppointmentId)
                        .header("Authorization", basicAuthorization("completion-groomer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"observations":"  Mantener cepillado suave  "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointmentId").value(internalAppointmentId))
                .andExpect(jsonPath("$.dogName").value("Perro a finalizar"))
                .andExpect(jsonPath("$.serviceNames[0]").value("Servicio finalización"))
                .andExpect(jsonPath("$.observations").value("Mantener cepillado suave"))
                .andExpect(jsonPath("$.status").value("COMPLETADA"));

        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", internalAppointmentId)
                        .header("Authorization", basicAuthorization("completion-groomer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.currentStatus").value("COMPLETADA"));

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}", internalAppointmentId)
                        .header("Authorization", basicAuthorization("completion-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETADA"))
                .andExpect(jsonPath("$.completionObservations").value("Mantener cepillado suave"))
                .andExpect(jsonPath("$.previousObservations[0].appointmentId").value(previousAppointmentId))
                .andExpect(jsonPath("$.previousObservations[0].observations").value("Cepillado suave recomendado"));

        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", b2bAppointmentId)
                        .header("Authorization", basicAuthorization("completion-groomer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETADA"))
                .andExpect(jsonPath("$.observations").isEmpty());

        this.mockMvc.perform(get("/api/peluquero/servicios")
                        .queryParam("date", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("completion-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("COMPLETADA"))
                .andExpect(jsonPath("$[1].status").value("COMPLETADA"));

        org.junit.jupiter.api.Assertions.assertEquals(
                2L,
                this.jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM servicio_peluqueria_realizado WHERE cita_id IN (?, ?)",
                        Long.class,
                        internalAppointmentId,
                        b2bAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "COMPLETADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        internalAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                groomerId,
                this.jdbcTemplate.queryForObject(
                        "SELECT peluquero_id FROM servicio_peluqueria_realizado WHERE cita_id = ?",
                        Long.class,
                        internalAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                1L,
                this.jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM servicio_peluqueria_realizado "
                                + "WHERE cita_id = ? AND realizado_en IS NOT NULL",
                        Long.class,
                        internalAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                reservationCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM reserva", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                incidentCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM incidencia", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                requestCountBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
    }

    @Test
    void groomerCannotFinalizeAnotherGroomersOrNonFinalizableServices() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long foreignCenterId = createCenter("B00000142", "PROPIA", "Centro ajeno finalización");
        long groomerId = createGroomer(ownCenterId, "completion-owner", "Ada", "Peluquera");
        long otherGroomerId = createGroomer(ownCenterId, "completion-other", "Noa", "Peluquera");
        long foreignGroomerId = createGroomer(foreignCenterId, "completion-foreign", "Mia", "Peluquera");
        long tutorId = createTutor(ownCenterId, "GROOM-COMPLETE-02");
        long ownDogId = createDog(ownCenterId, tutorId, "Perro de peluquero");
        long foreignDogId = createDog(foreignCenterId, null, "Perro de centro ajeno");
        long ownServiceId = createService(ownCenterId, "Servicio propio finalización");
        long foreignServiceId = createService(foreignCenterId, "Servicio centro ajeno");
        long confirmedAppointmentId = createAppointment(
                ownDogId, groomerId, ownServiceId, REQUEST_DATE.atTime(9, 0), "CONFIRMADA"
        );
        long otherGroomerAppointmentId = createAppointment(
                ownDogId, otherGroomerId, ownServiceId, REQUEST_DATE.atTime(10, 0), "CONFIRMADA"
        );
        long foreignAppointmentId = createAppointment(
                foreignDogId, foreignGroomerId, foreignServiceId, REQUEST_DATE.atTime(11, 0), "CONFIRMADA"
        );
        long foreignDogAssignedToOwnGroomerId = createAppointment(
                foreignDogId, groomerId, ownServiceId, REQUEST_DATE.atTime(11, 30), "CONFIRMADA"
        );
        long completedAppointmentId = createAppointment(
                ownDogId, groomerId, ownServiceId, REQUEST_DATE.atTime(12, 0), "COMPLETADA"
        );
        long cancelledAppointmentId = createAppointment(
                ownDogId, groomerId, ownServiceId, REQUEST_DATE.atTime(13, 0), "CANCELADA"
        );
        long requestedAppointmentId = createAppointment(
                ownDogId, groomerId, ownServiceId, REQUEST_DATE.atTime(14, 0), "SOLICITADA"
        );
        long unassignedAppointmentId = createUnassignedAppointment(
                ownDogId, ownServiceId, REQUEST_DATE.atTime(15, 0)
        );

        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", confirmedAppointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", confirmedAppointmentId)
                        .header("Authorization", basicAuthorization("tutor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", confirmedAppointmentId)
                        .header("Authorization", basicAuthorization("completion-owner"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"observations":"%s"}
                                """.formatted("x".repeat(2001))))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", otherGroomerAppointmentId)
                        .header("Authorization", basicAuthorization("completion-owner"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", foreignAppointmentId)
                        .header("Authorization", basicAuthorization("completion-owner"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(
                                "/api/peluquero/servicios/{id}/finalizacion",
                                foreignDogAssignedToOwnGroomerId
                        )
                        .header("Authorization", basicAuthorization("completion-owner"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", unassignedAppointmentId)
                        .header("Authorization", basicAuthorization("completion-owner"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isNotFound());

        for (long appointmentId : List.of(
                completedAppointmentId, cancelledAppointmentId, requestedAppointmentId
        )) {
            String expectedStatus = this.jdbcTemplate.queryForObject(
                    "SELECT estado FROM cita_peluqueria WHERE id = ?",
                    String.class,
                    appointmentId
            );
            this.mockMvc.perform(post("/api/peluquero/servicios/{id}/finalizacion", appointmentId)
                            .header("Authorization", basicAuthorization("completion-owner"))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("GROOMING_APPOINTMENT_NOT_FINALIZABLE"))
                    .andExpect(jsonPath("$.currentStatus").value(expectedStatus));
        }

        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        confirmedAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                0L,
                this.jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM servicio_peluqueria_realizado WHERE cita_id = ?",
                        Long.class,
                        confirmedAppointmentId
                )
        );
    }

    @Test
    void groomerReadsOnlyApprovedProfileFieldsForOwnConfirmedInternalAndB2bServices() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000129", "CLIENTE", "Guardería B2B ficha");
        long foreignCenterId = createCenter("B00000130", "PROPIA", "Centro ajeno ficha");
        long ownGroomerId = createGroomer(ownCenterId, "profile-groomer", "Ada", "Peluquera");
        long otherGroomerId = createGroomer(ownCenterId, "profile-groomer-other", "Noa", "Peluquera");
        createGroomer(clientCenterId, "profile-groomer-unconfigured", "Eva", "Centro cliente");
        long tutorId = createTutor(ownCenterId, "GROOM-PROFILE-01");
        long internalDogId = createDog(ownCenterId, tutorId, "Perro ficha completa");
        long b2bDogId = createDog(clientCenterId, null, "Perro ficha B2B");
        long emptyDogId = createDog(ownCenterId, tutorId, "Perro ficha vacía");
        long foreignDogId = createDog(foreignCenterId, null, "Perro ficha centro ajeno");
        long ownServiceId = createService(ownCenterId, "Servicio ficha propio");
        long foreignServiceId = createService(foreignCenterId, "Servicio ficha ajeno");
        long b2bRequestId = createRequest(
                clientCenterId,
                b2bDogId,
                ownServiceId,
                REQUEST_DATE,
                "CONFIRMADA",
                "Nota de solicitud que no pertenece a la ficha"
        );
        long internalAppointmentId = createAppointment(
                internalDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(9, 0),
                "CONFIRMADA"
        );
        long b2bAppointmentId = createAppointment(
                b2bDogId,
                ownGroomerId,
                b2bRequestId,
                ownServiceId,
                REQUEST_DATE.atTime(10, 0),
                "CONFIRMADA"
        );
        long emptyProfileAppointmentId = createAppointment(
                emptyDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(11, 0),
                "CONFIRMADA"
        );
        long requestedAppointmentId = createAppointment(
                emptyDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(11, 30),
                "SOLICITADA"
        );
        long completedAppointmentId = createAppointment(
                emptyDogId,
                ownGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(11, 45),
                "COMPLETADA"
        );
        long otherGroomerAppointmentId = createAppointment(
                internalDogId,
                otherGroomerId,
                ownServiceId,
                REQUEST_DATE.atTime(12, 0),
                "CONFIRMADA"
        );
        long foreignCenterAppointmentId = createAppointment(
                foreignDogId,
                ownGroomerId,
                foreignServiceId,
                REQUEST_DATE.atTime(13, 0),
                "CONFIRMADA"
        );
        this.jdbcTemplate.update("""
                INSERT INTO ficha_peluqueria (perro_id, tipo_pelo, notas)
                VALUES (?, 'Doble capa', 'Cepillado suave antes del baño')
                """, internalDogId);
        this.jdbcTemplate.update("""
                UPDATE perro
                SET temperamento = 'Tranquilo durante la manipulación',
                    pautas_alimentacion = 'Dato privado fuera de la ficha de peluquería'
                WHERE id = ?
                """, internalDogId);
        long appointmentsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );
        long profilesBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM ficha_peluqueria",
                Long.class
        );

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", internalAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogName").value("Perro ficha completa"))
                .andExpect(jsonPath("$.coatType").value("Doble capa"))
                .andExpect(jsonPath("$.notes").value("Cepillado suave antes del baño"))
                .andExpect(jsonPath("$.temperament").value("Tranquilo durante la manipulación"))
                .andExpect(jsonPath("$.feedingInstructions").doesNotExist())
                .andExpect(jsonPath("$.allergies").doesNotExist())
                .andExpect(jsonPath("$.medications").doesNotExist())
                .andExpect(jsonPath("$.appointmentId").doesNotExist());

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", b2bAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dogName").value("Perro ficha B2B"))
                .andExpect(jsonPath("$.coatType").value(nullValue()))
                .andExpect(jsonPath("$.notes").value(nullValue()))
                .andExpect(jsonPath("$.temperament").value(nullValue()));

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", emptyProfileAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coatType").value(nullValue()))
                .andExpect(jsonPath("$.notes").value(nullValue()))
                .andExpect(jsonPath("$.temperament").value(nullValue()));

        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", requestedAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", completedAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isOk());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", Long.MAX_VALUE)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", otherGroomerAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", foreignCenterAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", internalAppointmentId))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", internalAppointmentId)
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/peluquero/servicios/{id}/ficha", internalAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer-unconfigured")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMER_ACCOUNT_NOT_CONFIGURED"));
        this.mockMvc.perform(post("/api/peluquero/servicios/{id}/ficha", internalAppointmentId)
                        .header("Authorization", basicAuthorization("profile-groomer"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isMethodNotAllowed());

        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                profilesBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ficha_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "Tranquilo durante la manipulación",
                this.jdbcTemplate.queryForObject(
                        "SELECT temperamento FROM perro WHERE id = ?",
                        String.class,
                        internalDogId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        internalAppointmentId
                )
        );
    }

    @Test
    void receptionAssignsOnlyVisiblePendingAppointmentsAndPublishesThemInAgenda() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000118", "CLIENTE", "Guardería B2B asignación");
        long otherCenterId = createCenter("B00000119", "PROPIA", "Centro ajeno asignación");
        long groomerId = createGroomer(ownCenterId, "assignment-groomer", "Ada", "Peluquera");
        long foreignGroomerId = createGroomer(otherCenterId, "assignment-groomer-foreign", "Noa", "Ajena");
        long tutorId = createTutor(ownCenterId, "GROOM-ASG-01");
        long internalDogId = createDog(ownCenterId, tutorId, "Perro interno pendiente");
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B pendiente");
        long otherB2bDogId = createDog(clientCenterId, null, "Otro perro B2B pendiente");
        long foreignDogId = createDog(otherCenterId, null, "Perro ajeno pendiente");
        long serviceId = createService(ownCenterId, "Servicio asignación");
        long foreignServiceId = createService(otherCenterId, "Servicio ajeno asignación");
        long requestId = createRequest(
                clientCenterId,
                b2bDogId,
                serviceId,
                REQUEST_DATE,
                "SOLICITADA",
                "Observaciones originales B2B"
        );
        long mismatchedRequestId = createRequest(
                clientCenterId,
                otherB2bDogId,
                serviceId,
                REQUEST_DATE,
                "SOLICITADA",
                "Solicitud vinculada a otro perro"
        );
        long internalAppointmentId = createUnassignedAppointment(
                internalDogId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 9, 0)
        );
        long b2bAppointmentId = createUnassignedAppointment(
                b2bDogId,
                requestId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 10, 0)
        );
        long inconsistentB2bAppointmentId = createUnassignedAppointment(
                b2bDogId,
                mismatchedRequestId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 10, 30)
        );
        long foreignAppointmentId = createUnassignedAppointment(
                foreignDogId,
                foreignServiceId,
                LocalDateTime.of(2026, 11, 25, 11, 0)
        );
        long alreadyAssignedId = createAppointment(
                internalDogId,
                groomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 12, 0),
                "CONFIRMADA"
        );
        LocalDateTime adjustedStart = LocalDateTime.of(2099, 12, 30, 14, 30);

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria")
                        .queryParam("status", "PENDIENTE_ASIGNACION")
                        .queryParam("from", REQUEST_DATE.toString())
                        .queryParam("to", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].id").value(internalAppointmentId))
                .andExpect(jsonPath("$.items[1].id").value(b2bAppointmentId))
                .andExpect(jsonPath("$.items[1].origin").value("B2B"));

        String internalAssignment = """
                {
                  "groomerId": %d,
                  "location": "DESPLAZADO",
                  "date": "2099-12-30",
                  "time": "14:30",
                  "status": "COMPLETADA",
                  "centerId": %d,
                  "receptionistId": 1
                }
                """.formatted(groomerId, otherCenterId);
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                internalAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(internalAssignment))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(internalAppointmentId))
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.groomerName").value("Ada Peluquera"))
                .andExpect(jsonPath("$.location").value("DESPLAZADO"))
                .andExpect(jsonPath("$.date").value("2099-12-30"))
                .andExpect(jsonPath("$.time").value("14:30:00"));

        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        internalAppointmentId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                adjustedStart,
                this.jdbcTemplate.queryForObject(
                        "SELECT inicio FROM cita_peluqueria WHERE id = ?",
                        LocalDateTime.class,
                        internalAppointmentId
                )
        );

        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", groomerId)
                        .queryParam("date", "2099-12-30")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointments[0].id").value(internalAppointmentId))
                .andExpect(jsonPath("$.appointments[0].groomerName").value("Ada Peluquera"));

        String b2bAssignment = """
                {
                  "groomerId": %d,
                  "location": "EN_INSTALACIONES",
                  "date": "2099-12-30",
                  "time": "15:30"
                }
                """.formatted(groomerId);
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                b2bAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bAssignment))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("B2B"))
                .andExpect(jsonPath("$.customerName").value("Guardería B2B asignación"))
                .andExpect(jsonPath("$.status").value("CONFIRMADA"));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                internalAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bAssignment))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMING_APPOINTMENT_NOT_PENDING"));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                alreadyAssignedId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bAssignment))
                .andExpect(status().isConflict());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                foreignAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bAssignment))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/{id}", inconsistentB2bAppointmentId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isNotFound());
        long pendingForForeignGroomerCheck = createUnassignedAppointment(
                internalDogId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 13, 0)
        );
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                pendingForForeignGroomerCheck
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "groomerId": %d,
                                  "location": "EN_INSTALACIONES",
                                  "date": "2099-12-30",
                                  "time": "16:30"
                                }
                                """.formatted(foreignGroomerId)))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                pendingForForeignGroomerCheck
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "groomerId": %d,
                                  "location": "INVALIDA",
                                  "date": "2099-12-30",
                                  "time": "16:30"
                                }
                                """.formatted(groomerId)))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                alreadyAssignedId
                        )
                        .header("Authorization", basicAuthorization("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(b2bAssignment))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/asignacion",
                                foreignAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "groomerId": %d,
                                  "location": "EN_INSTALACIONES",
                                  "date": "2099-12-30",
                                  "time": "16:30"
                                }
                                """.formatted(groomerId)))
                .andExpect(status().isNotFound());

        long requestStatus = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria WHERE id = ? AND estado = 'SOLICITADA'",
                Long.class,
                requestId
        );
        org.junit.jupiter.api.Assertions.assertEquals(1L, requestStatus);
        org.junit.jupiter.api.Assertions.assertEquals(
                "Observaciones originales B2B",
                this.jdbcTemplate.queryForObject(
                        "SELECT notas FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        requestId
                )
        );
    }

    @Test
    void groomingAppointmentCreationRequiresReceptionAndRequiredFields() throws Exception {
        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("tutor"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dogId": 0,
                                  "serviceId": 0,
                                  "date": "2099-12-30",
                                  "time": "10:30"
                                }
                                """))
                .andExpect(status().isForbidden());

        this.mockMvc.perform(post("/api/recepcion/citas-peluqueria")
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void appointmentWithInconsistentOptionalRequestRemainsVisibleWithoutItsNotes() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000113", "CLIENTE", "Centro cliente inconsistente");
        long tutorId = createTutor(ownCenterId, "GROOM-APT-02");
        long dogId = createDog(ownCenterId, tutorId, "Perro cita inconsistente");
        long serviceId = createService(ownCenterId, "Servicio cita inconsistente");
        long groomerId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = 'recepcionista'",
                Long.class
        );
        this.jdbcTemplate.update("""
                INSERT INTO solicitud_peluqueria
                    (centro_cliente_id, modalidad, fecha_solicitada, estado, notas)
                VALUES (?, 'EN_INSTALACIONES', ?, 'SOLICITADA', 'Nota de solicitud ajena')
                """, clientCenterId, REQUEST_DATE);
        long inconsistentRequestId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM solicitud_peluqueria WHERE centro_cliente_id = ?",
                Long.class,
                clientCenterId
        );
        long appointmentId = createAppointment(
                dogId,
                groomerId,
                inconsistentRequestId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 12, 0),
                "SOLICITADA"
        );

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria")
                        .queryParam("from", REQUEST_DATE.toString())
                        .queryParam("to", REQUEST_DATE.toString())
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].id").value(appointmentId))
                .andExpect(jsonPath("$.items[0].dogName").value("Perro cita inconsistente"));

        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/{id}", appointmentId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointmentId))
                .andExpect(jsonPath("$.notes").value(nullValue()));
    }

    @Test
    void receptionReschedulesAppointmentsAndKeepsStateAssignmentAndAgenda() throws Exception {
        long baselineAppointments = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000132", "CLIENTE", "Guardería B2B reprogramación");
        long otherCenterId = createCenter("B00000133", "PROPIA", "Centro ajeno reprogramación");
        long groomerId = createGroomer(ownCenterId, "reschedule-groomer", "Ada", "Peluquera");
        long foreignGroomerId = createGroomer(otherCenterId, "reschedule-groomer-foreign", "Noa", "Ajena");
        long internalDogId = createDog(
                ownCenterId,
                createTutor(ownCenterId, "GROOM-RESCHEDULE-01"),
                "Perro interno reprogramación"
        );
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B reprogramación");
        long foreignDogId = createDog(otherCenterId, null, "Perro ajeno reprogramación");
        long serviceId = createService(ownCenterId, "Servicio reprogramación");
        long foreignServiceId = createService(otherCenterId, "Servicio ajeno reprogramación");
        long b2bRequestId = createRequest(
                clientCenterId,
                b2bDogId,
                serviceId,
                REQUEST_DATE,
                "CONFIRMADA",
                "Solicitud B2B conservada"
        );
        long assignedInternalId = createAppointment(
                internalDogId,
                groomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 9, 0),
                "CONFIRMADA"
        );
        long pendingInternalId = createUnassignedAppointment(
                internalDogId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 10, 0)
        );
        long pendingB2bId = createUnassignedAppointment(
                b2bDogId,
                b2bRequestId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 11, 0)
        );
        long completedId = createAppointment(
                internalDogId,
                groomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 12, 0),
                "COMPLETADA"
        );
        long cancelledId = createAppointment(
                internalDogId,
                groomerId,
                serviceId,
                LocalDateTime.of(2026, 11, 25, 13, 0),
                "CANCELADA"
        );
        long foreignAppointmentId = createAppointment(
                foreignDogId,
                foreignGroomerId,
                foreignServiceId,
                LocalDateTime.of(2026, 11, 25, 14, 0),
                "CONFIRMADA"
        );

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                assignedInternalId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-30", "time": "14:30", "status": "CANCELADA"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.groomerId").value(groomerId))
                .andExpect(jsonPath("$.location").value("EN_INSTALACIONES"))
                .andExpect(jsonPath("$.date").value("2099-12-30"))
                .andExpect(jsonPath("$.time").value("14:30:00"));

        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", groomerId)
                        .queryParam("date", "2099-12-30")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointments[0].id").value(assignedInternalId));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                pendingInternalId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-31", "time": "16:00"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDIENTE_ASIGNACION"))
                .andExpect(jsonPath("$.groomerId").value(nullValue()))
                .andExpect(jsonPath("$.location").value(nullValue()));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                pendingB2bId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-31", "time": "17:00"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("B2B"))
                .andExpect(jsonPath("$.status").value("PENDIENTE_ASIGNACION"));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                completedId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-31", "time": "18:00"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROOMING_APPOINTMENT_NOT_MODIFIABLE"));
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                cancelledId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-31", "time": "18:00"}
                                """))
                .andExpect(status().isConflict());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                foreignAppointmentId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-12-31", "time": "18:00"}
                                """))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/reprogramacion",
                                assignedInternalId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2099-02-30", "time": "25:00"}
                                """))
                .andExpect(status().isBadRequest());

        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        assignedInternalId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        b2bRequestId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                baselineAppointments + 6,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
    }

    @Test
    void receptionCancelsAppointmentsWithoutDeletingAndRequiresReason() throws Exception {
        long ownCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000134", "CLIENTE", "Guardería B2B cancelación");
        long otherCenterId = createCenter("B00000135", "PROPIA", "Centro ajeno cancelación");
        long groomerId = createGroomer(ownCenterId, "cancel-groomer", "Ada", "Peluquera");
        long foreignGroomerId = createGroomer(otherCenterId, "cancel-groomer-foreign", "Noa", "Ajena");
        long internalDogId = createDog(
                ownCenterId,
                createTutor(ownCenterId, "GROOM-CANCEL-01"),
                "Perro interno cancelación"
        );
        long b2bDogId = createDog(clientCenterId, null, "Perro B2B cancelación");
        long foreignDogId = createDog(otherCenterId, null, "Perro ajeno cancelación");
        long serviceId = createService(ownCenterId, "Servicio cancelación");
        long foreignServiceId = createService(otherCenterId, "Servicio ajeno cancelación");
        long b2bRequestId = createRequest(
                clientCenterId,
                b2bDogId,
                serviceId,
                REQUEST_DATE,
                "CONFIRMADA",
                "Solicitud no modificable"
        );
        long assignedId = createAppointment(
                b2bDogId,
                groomerId,
                b2bRequestId,
                serviceId,
                LocalDateTime.of(2099, 12, 30, 9, 0),
                "CONFIRMADA"
        );
        long pendingId = createUnassignedAppointment(
                internalDogId,
                serviceId,
                LocalDateTime.of(2099, 12, 30, 10, 0)
        );
        long pendingB2bId = createUnassignedAppointment(
                b2bDogId,
                b2bRequestId,
                serviceId,
                LocalDateTime.of(2099, 12, 30, 10, 30)
        );
        long foreignId = createAppointment(
                foreignDogId,
                foreignGroomerId,
                foreignServiceId,
                LocalDateTime.of(2099, 12, 30, 11, 0),
                "CONFIRMADA"
        );
        long originalAppointmentCount = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria",
                Long.class
        );
        String cancellationBody = """
                {"reason": "  El tutor ha solicitado cambiar la fecha  "}
                """;

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                assignedId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancellationBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.cancellationReason").value("El tutor ha solicitado cambiar la fecha"))
                .andExpect(jsonPath("$.groomerId").value(groomerId));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                pendingId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "No se puede atender en la fecha acordada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"))
                .andExpect(jsonPath("$.groomerId").value(nullValue()))
                .andExpect(jsonPath("$.cancellationReason").value("No se puede atender en la fecha acordada"));

        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                pendingB2bId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "La guardería cliente solicita cancelar"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.origin").value("B2B"))
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/{id}", pendingId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        this.mockMvc.perform(get("/api/recepcion/citas-peluqueria/{id}", pendingB2bId)
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
        this.mockMvc.perform(get("/api/recepcion/peluqueros/{id}/agenda", groomerId)
                        .queryParam("date", "2099-12-30")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appointments[0].id").value(assignedId))
                .andExpect(jsonPath("$.appointments[0].status").value("CANCELADA"));
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                assignedId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancellationBody))
                .andExpect(status().isConflict());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                foreignId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cancellationBody))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                pendingId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "   "}
                                """))
                .andExpect(status().isBadRequest());
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/{id}/cancelacion",
                                pendingId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason": "%s"}
                                """.formatted("x".repeat(2001))))
                .andExpect(status().isBadRequest());

        org.junit.jupiter.api.Assertions.assertEquals(
                originalAppointmentCount,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "CANCELADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        assignedId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "El tutor ha solicitado cambiar la fecha",
                this.jdbcTemplate.queryForObject(
                        "SELECT motivo_cancelacion FROM cita_peluqueria WHERE id = ?",
                        String.class,
                        assignedId
                )
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                "CONFIRMADA",
                this.jdbcTemplate.queryForObject(
                        "SELECT estado FROM solicitud_peluqueria WHERE id = ?",
                        String.class,
                        b2bRequestId
                )
        );
    }

    @Test
    void clientDaycareTracksOnlyItsFutureConfirmedAndRecordedCompletedServices() throws Exception {
        long providerCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000151", "CLIENTE", "Guardería seguimiento A");
        long foreignClientCenterId = createCenter("B00000152", "CLIENTE", "Guardería seguimiento B");
        long emptyClientCenterId = createCenter("B00000153", "CLIENTE", "Guardería seguimiento vacía");
        createClientUser(clientCenterId, "client-tracking-a");
        createClientUser(foreignClientCenterId, "client-tracking-b");
        createClientUser(emptyClientCenterId, "client-tracking-empty");
        long groomerId = createGroomer(providerCenterId, "tracking-groomer", "Peluquero", "Seguimiento");
        long serviceId = createService(providerCenterId, "Servicio seguimiento B2B");
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Europe/Madrid"));

        long nearerDogId = createDog(clientCenterId, null, "Perro cita cercana");
        long laterDogId = createDog(clientCenterId, null, "Perro cita posterior");
        long completedDogId = createDog(clientCenterId, null, "Perro servicio finalizado");
        long completedWithoutNotesDogId = createDog(clientCenterId, null, "Perro finalizado sin notas");
        long pastConfirmedDogId = createDog(clientCenterId, null, "Perro confirmación pasada");
        long cancelledDogId = createDog(clientCenterId, null, "Perro cita cancelada");
        long requestedDogId = createDog(clientCenterId, null, "Perro cita solicitada");
        long foreignDogId = createDog(foreignClientCenterId, null, "Perro de otra guardería");
        long internalTutorId = createTutor(providerCenterId, "TRACKING-INTERNAL-01");
        long internalDogId = createDog(providerCenterId, internalTutorId, "Perro de guardería interna");

        long nearerRequestId = createRequest(clientCenterId, nearerDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null);
        long laterRequestId = createRequest(clientCenterId, laterDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null);
        long completedRequestId = createRequest(clientCenterId, completedDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null);
        long completedWithoutNotesRequestId = createRequest(
                clientCenterId, completedWithoutNotesDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null
        );
        long pastConfirmedRequestId = createRequest(
                clientCenterId, pastConfirmedDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null
        );
        long cancelledRequestId = createRequest(clientCenterId, cancelledDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null);
        long requestedRequestId = createRequest(clientCenterId, requestedDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null);
        long foreignRequestId = createRequest(
                foreignClientCenterId, foreignDogId, serviceId, REQUEST_DATE, "CONFIRMADA", null
        );

        long nearerAppointmentId = createAppointment(
                nearerDogId, groomerId, nearerRequestId, serviceId, now.plusDays(1), "CONFIRMADA"
        );
        long laterAppointmentId = createAppointment(
                laterDogId, groomerId, laterRequestId, serviceId, now.plusDays(3), "CONFIRMADA"
        );
        this.jdbcTemplate.update(
                "UPDATE cita_peluqueria SET lugar = 'DESPLAZADO' WHERE id = ?",
                laterAppointmentId
        );
        long completedAppointmentId = createAppointment(
                completedDogId, groomerId, completedRequestId, serviceId, now.minusDays(2), "COMPLETADA"
        );
        long completedWithoutNotesAppointmentId = createAppointment(
                completedWithoutNotesDogId, groomerId, completedWithoutNotesRequestId, serviceId,
                now.minusDays(1), "COMPLETADA"
        );
        long pastConfirmedAppointmentId = createAppointment(
                pastConfirmedDogId, groomerId, pastConfirmedRequestId, serviceId, now.minusDays(1), "CONFIRMADA"
        );
        long cancelledAppointmentId = createAppointment(
                cancelledDogId, groomerId, cancelledRequestId, serviceId, now.plusDays(2), "CANCELADA"
        );
        long requestedAppointmentId = createAppointment(
                requestedDogId, groomerId, requestedRequestId, serviceId, now.plusDays(2), "SOLICITADA"
        );
        long foreignAppointmentId = createAppointment(
                foreignDogId, groomerId, foreignRequestId, serviceId, now.plusDays(1), "CONFIRMADA"
        );
        long internalAppointmentId = createAppointment(
                internalDogId, groomerId, serviceId, now.plusDays(1), "CONFIRMADA"
        );
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria_realizado
                    (cita_id, peluquero_id, realizado_en, observaciones)
                VALUES (?, ?, ?, ?)
                """, completedAppointmentId, groomerId, now.minusDays(2), "NOTA INTERNA QUE NO DEBE EXPONERSE");
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria_realizado
                    (cita_id, peluquero_id, realizado_en, observaciones)
                VALUES (?, ?, ?, NULL)
                """, completedWithoutNotesAppointmentId, groomerId, now.minusDays(1));

        long appointmentsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM cita_peluqueria", Long.class
        );
        long recordsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM servicio_peluqueria_realizado", Long.class
        );
        long requestsBefore = this.jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM solicitud_peluqueria", Long.class
        );

        this.mockMvc.perform(get("/api/guarderia-cliente/servicios-seguimiento"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/guarderia-cliente/servicios-seguimiento")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/guarderia-cliente/servicios-seguimiento")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED"));

        this.mockMvc.perform(get("/api/guarderia-cliente/servicios-seguimiento")
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].id").value(nearerAppointmentId))
                .andExpect(jsonPath("$[0].status").value("CONFIRMADA"))
                .andExpect(jsonPath("$[0].dogId").value(nearerDogId))
                .andExpect(jsonPath("$[0].dogName").value("Perro cita cercana"))
                .andExpect(jsonPath("$[0].serviceNames[0]").value("Servicio seguimiento B2B"))
                .andExpect(jsonPath("$[0].location").value("EN_INSTALACIONES"))
                .andExpect(jsonPath("$[1].id").value(laterAppointmentId))
                .andExpect(jsonPath("$[1].location").value("DESPLAZADO"))
                .andExpect(jsonPath("$[2].id").value(completedWithoutNotesAppointmentId))
                .andExpect(jsonPath("$[2].status").value("COMPLETADA"))
                .andExpect(jsonPath("$[3].id").value(completedAppointmentId))
                .andExpect(jsonPath("$[3].status").value("COMPLETADA"))
                .andExpect(jsonPath("$[3].observations").doesNotExist())
                .andExpect(jsonPath("$[3].completionObservations").doesNotExist());
        this.mockMvc.perform(get(
                                "/api/guarderia-cliente/servicios-seguimiento/{id}",
                                nearerAppointmentId
                        )
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.scheduledAt").exists())
                .andExpect(jsonPath("$.completedAt").doesNotExist());
        this.mockMvc.perform(get(
                                "/api/guarderia-cliente/servicios-seguimiento/{id}",
                                completedAppointmentId
                        )
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETADA"))
                .andExpect(jsonPath("$.completedAt").exists())
                .andExpect(jsonPath("$.observations").doesNotExist());
        this.mockMvc.perform(get("/api/guarderia-cliente/servicios-seguimiento")
                        .header("Authorization", basicAuthorization("client-tracking-empty")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get(
                                "/api/guarderia-cliente/servicios-seguimiento/{id}",
                                foreignAppointmentId
                        )
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/guarderia-cliente/servicios-seguimiento/{id}",
                                internalAppointmentId
                        )
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/guarderia-cliente/servicios-seguimiento/{id}",
                                cancelledAppointmentId
                        )
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(get(
                                "/api/guarderia-cliente/servicios-seguimiento/{id}",
                                requestedAppointmentId
                        )
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post("/api/guarderia-cliente/servicios-seguimiento")
                        .header("Authorization", basicAuthorization("client-tracking-a")))
                .andExpect(status().isMethodNotAllowed());

        org.junit.jupiter.api.Assertions.assertEquals(
                appointmentsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM cita_peluqueria", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                recordsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM servicio_peluqueria_realizado", Long.class)
        );
        org.junit.jupiter.api.Assertions.assertEquals(
                requestsBefore,
                this.jdbcTemplate.queryForObject("SELECT COUNT(*) FROM solicitud_peluqueria", Long.class)
        );
    }

    @Test
    void clientGroomingNotificationsAreGeneratedReadAndIsolatedByAuthenticatedCenter() throws Exception {
        long providerCenterId = centerId(CENTER_CIF);
        long clientCenterId = createCenter("B00000180", "CLIENTE", "Guardería avisos");
        long foreignClientCenterId = createCenter("B00000181", "CLIENTE", "Otra guardería avisos");
        long emptyClientCenterId = createCenter("B00000182", "CLIENTE", "Guardería sin avisos");
        createClientUser(clientCenterId, "client-notifications-a");
        createClientUser(foreignClientCenterId, "client-notifications-b");
        createClientUser(emptyClientCenterId, "client-notifications-empty");
        long firstDogId = createDog(clientCenterId, null, "Perro confirmación aviso");
        long secondDogId = createDog(clientCenterId, null, "Perro rechazo aviso");
        long pendingDogId = createDog(clientCenterId, null, "Perro solicitud pendiente");
        long foreignDogId = createDog(foreignClientCenterId, null, "Perro de otra guardería");
        long serviceId = createService(providerCenterId, "Servicio avisos B2B");
        // HSQLDB inicia esta identidad en 0, que no es válido en las rutas REST.
        long identitySeedDogId = createDog(clientCenterId, null, "Perro semilla identidad");
        createRequest(
                clientCenterId, identitySeedDogId, serviceId, REQUEST_DATE, "SOLICITADA", null
        );
        long confirmationRequestId = createRequest(
                clientCenterId, firstDogId, serviceId, REQUEST_DATE, "SOLICITADA", "Nota de solicitud"
        );
        long rejectionRequestId = createRequest(
                clientCenterId, secondDogId, serviceId, REQUEST_DATE, "SOLICITADA", null
        );
        long pendingRequestId = createRequest(
                clientCenterId, pendingDogId, serviceId, REQUEST_DATE, "SOLICITADA", null
        );
        long foreignRequestId = createRequest(
                foreignClientCenterId, foreignDogId, serviceId, REQUEST_DATE, "SOLICITADA", null
        );

        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones")
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones/contador")
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones/contador")
                        .header("Authorization", basicAuthorization("client-notifications-empty")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones"))
                .andExpect(status().isUnauthorized());
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones")
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isForbidden());
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones")
                        .header("Authorization", basicAuthorization("tutor")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CLIENT_GROOMING_ACCOUNT_NOT_CONFIGURED"));

        this.mockMvc.perform(post(
                                "/api/recepcion/solicitudes-peluqueria/{id}/confirmar",
                                confirmationRequestId
                        )
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isConflict());
        org.junit.jupiter.api.Assertions.assertEquals(
                0L,
                this.jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM aviso_solicitud_peluqueria_cliente",
                        Long.class
                )
        );

        java.time.LocalDate appointmentDate = java.time.LocalDate.now(
                java.time.ZoneId.of("Europe/Madrid")
        ).plusDays(5);
        this.mockMvc.perform(post(
                                "/api/recepcion/citas-peluqueria/desde-solicitud/{requestId}",
                                confirmationRequestId
                        )
                        .header("Authorization", basicAuthorization("recepcionista"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date":"%s","time":"10:30","notes":"Cita aceptada"}
                                """.formatted(appointmentDate)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDIENTE_ASIGNACION"));
        this.mockMvc.perform(post(
                                "/api/recepcion/solicitudes-peluqueria/{id}/rechazar",
                                rejectionRequestId
                        )
                        .header("Authorization", basicAuthorization("recepcionista")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECHAZADA"));

        Long confirmationNotificationId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM aviso_solicitud_peluqueria_cliente WHERE solicitud_id = ?",
                Long.class,
                confirmationRequestId
        );
        Long rejectionNotificationId = this.jdbcTemplate.queryForObject(
                "SELECT id FROM aviso_solicitud_peluqueria_cliente WHERE solicitud_id = ?",
                Long.class,
                rejectionRequestId
        );
        this.jdbcTemplate.update(
                "UPDATE aviso_solicitud_peluqueria_cliente SET creado_en = ? WHERE id = ?",
                java.time.LocalDateTime.of(2026, 12, 1, 10, 0),
                rejectionNotificationId
        );
        this.jdbcTemplate.update(
                "UPDATE aviso_solicitud_peluqueria_cliente SET creado_en = ? WHERE id = ?",
                java.time.LocalDateTime.of(2026, 12, 2, 10, 0),
                confirmationNotificationId
        );

        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones")
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].type").value("CONFIRMACION"))
                .andExpect(jsonPath("$[0].dogId").value(firstDogId))
                .andExpect(jsonPath("$[0].dogName").value("Perro confirmación aviso"))
                .andExpect(jsonPath("$[0].serviceNames[0]").value("Servicio avisos B2B"))
                .andExpect(jsonPath("$[0].servicePrices[0].serviceName").value("Servicio avisos B2B"))
                .andExpect(jsonPath("$[0].servicePrices[0].price").value(35.0))
                .andExpect(jsonPath("$[0].location").value(nullValue()))
                .andExpect(jsonPath("$[0].read").value(false))
                .andExpect(jsonPath("$[1].type").value("RECHAZO"))
                .andExpect(jsonPath("$[1].dogName").value("Perro rechazo aviso"));
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones/contador")
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(2));
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones")
                        .header("Authorization", basicAuthorization("client-notifications-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones/contador")
                        .header("Authorization", basicAuthorization("client-notifications-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));
        this.mockMvc.perform(get("/api/guarderia-cliente/avisos/{id}", confirmationNotificationId)
                        .header("Authorization", basicAuthorization("client-notifications-b")))
                .andExpect(status().isNotFound());
        this.mockMvc.perform(post("/api/guarderia-cliente/avisos/{id}/lectura", confirmationNotificationId)
                        .header("Authorization", basicAuthorization("client-notifications-b")))
                .andExpect(status().isNotFound());

        this.mockMvc.perform(post("/api/guarderia-cliente/avisos/{id}/lectura", confirmationNotificationId)
                        .header("Authorization", basicAuthorization("client-notifications-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"centerId":%d,"read":false,"status":"RECHAZADA"}
                                """.formatted(foreignClientCenterId)))
                .andExpect(status().isNoContent());
        this.mockMvc.perform(get("/api/guarderia-cliente/notificaciones/contador")
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));
        this.mockMvc.perform(post("/api/guarderia-cliente/avisos/{id}/lectura", confirmationNotificationId)
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isNoContent());
        this.mockMvc.perform(get("/api/guarderia-cliente/avisos/{id}", confirmationNotificationId)
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value(confirmationRequestId))
                .andExpect(jsonPath("$.resultStatus").value("CONFIRMADA"))
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.appointments[0].status").value("PENDIENTE_ASIGNACION"));
        this.mockMvc.perform(get("/api/guarderia-cliente/avisos/{id}", rejectionNotificationId)
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requestId").value(rejectionRequestId))
                .andExpect(jsonPath("$.resultStatus").value("RECHAZADA"))
                .andExpect(jsonPath("$.appointments.length()").value(0));
        org.junit.jupiter.api.Assertions.assertEquals(
                0L,
                this.jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM aviso_solicitud_peluqueria_cliente WHERE solicitud_id IN (?, ?)",
                        Long.class,
                        pendingRequestId,
                        foreignRequestId
                )
        );
        this.mockMvc.perform(get("/api/guarderia-cliente/avisos/0")
                        .header("Authorization", basicAuthorization("client-notifications-a")))
                .andExpect(status().isBadRequest());
    }

    private long createCenter(String cif, String type, String name) {
        this.jdbcTemplate.update("""
                INSERT INTO centro (nombre, tipo, cif, direccion, activo)
                VALUES (?, ?, ?, 'Dirección de prueba', TRUE)
                """, name, type, cif);
        return centerId(cif);
    }

    private long createTutor(long centerId, String dni) {
        this.jdbcTemplate.update("""
                INSERT INTO tutor (centro_id, nombre, apellidos, dni, email, telefono)
                VALUES (?, 'Tutor', ?, ?, ?, '981000101')
                """, centerId, dni, dni, dni.toLowerCase() + "@example.test");
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM tutor WHERE centro_id = ? AND dni = ?",
                Long.class,
                centerId,
                dni
        );
    }

    private long createDog(long centerId, Long tutorId, String name) {
        this.jdbcTemplate.update("""
                INSERT INTO perro (centro_id, tutor_id, nombre, tamano, activo)
                VALUES (?, ?, ?, 'MEDIANO', TRUE)
                """, centerId, tutorId, name);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM perro WHERE centro_id = ? AND nombre = ?",
                Long.class,
                centerId,
                name
        );
    }

    private long createService(long centerId, String name) {
        this.jdbcTemplate.update("""
                INSERT INTO servicio_peluqueria (centro_id, nombre, duracion_min, precio, activo)
                VALUES (?, ?, 60, 35.00, TRUE)
                """, centerId, name);
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM servicio_peluqueria WHERE centro_id = ? AND nombre = ?",
                Long.class,
                centerId,
                name
        );
    }

    private long createGroomer(long centerId, String username, String firstName, String lastName) {
        this.jdbcTemplate.update("""
                INSERT INTO usuarios (
                    centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo, creado_en
                )
                SELECT ?, role.id, ?, ?, ?, ?, ?, receptionist.password_hash, TRUE, CURRENT_TIMESTAMP
                FROM rol role
                JOIN usuarios receptionist ON receptionist.username = 'recepcionista'
                WHERE role.nombre = 'PELUQUERO'
                """,
                centerId,
                firstName,
                lastName,
                "GA" + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                username + "@example.test",
                username
        );
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = ?",
                Long.class,
                username
        );
    }

    private long createClientUser(long centerId, String username) {
        this.jdbcTemplate.update("""
                INSERT INTO usuarios (
                    centro_id, rol_id, nombre, apellidos, dni, email, username, password_hash, activo, creado_en
                )
                SELECT ?, role.id, 'Guardería', 'Cliente', ?, ?, ?, receptionist.password_hash,
                       TRUE, CURRENT_TIMESTAMP
                FROM rol role
                JOIN usuarios receptionist ON receptionist.username = 'recepcionista'
                WHERE role.nombre = 'TUTOR'
                """,
                centerId,
                "GC" + UUID.randomUUID().toString().replace("-", "").substring(0, 16),
                username + "@example.test",
                username
        );
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM usuarios WHERE username = ?",
                Long.class,
                username
        );
    }

    private long createUnassignedAppointment(long dogId, long serviceId, LocalDateTime startAt) {
        return createUnassignedAppointment(dogId, null, serviceId, startAt);
    }

    private long createUnassignedAppointment(
            long dogId,
            Long requestId,
            long serviceId,
            LocalDateTime startAt
    ) {
        this.jdbcTemplate.update("""
                INSERT INTO cita_peluqueria
                    (perro_id, peluquero_id, solicitud_id, inicio, duracion_min, lugar, estado)
                VALUES (?, NULL, ?, ?, 60, NULL, 'PENDIENTE_ASIGNACION')
                """, dogId, requestId, startAt);
        long appointmentId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM cita_peluqueria WHERE perro_id = ? AND inicio = ?",
                Long.class,
                dogId,
                startAt
        );
        this.jdbcTemplate.update(
                "INSERT INTO cita_servicio (cita_id, servicio_id) VALUES (?, ?)",
                appointmentId,
                serviceId
        );
        return appointmentId;
    }

    private long createRequest(
            long customerCenterId,
            long dogId,
            long serviceId,
            LocalDate date,
            String status,
            String notes
    ) {
        this.jdbcTemplate.update("""
                INSERT INTO solicitud_peluqueria
                    (centro_cliente_id, perro_id, modalidad, fecha_solicitada, hora_solicitada, estado, notas)
                VALUES (?, ?, 'EN_INSTALACIONES', ?, '10:30:00', ?, ?)
                """, customerCenterId, dogId, date, status, notes);
        long requestId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM solicitud_peluqueria WHERE centro_cliente_id = ? AND perro_id = ?",
                Long.class,
                customerCenterId,
                dogId
        );
        this.jdbcTemplate.update("""
                INSERT INTO solicitud_peluqueria_servicio (solicitud_id, servicio_id) VALUES (?, ?)
                """, requestId, serviceId);
        return requestId;
    }

    private long createAppointment(
            long dogId,
            long groomerId,
            long serviceId,
            LocalDateTime startAt,
            String status
    ) {
        return createAppointment(dogId, groomerId, null, serviceId, startAt, status);
    }

    private long createAppointment(
            long dogId,
            long groomerId,
            Long requestId,
            long serviceId,
            LocalDateTime startAt,
            String status
    ) {
        this.jdbcTemplate.update("""
                INSERT INTO cita_peluqueria
                    (perro_id, peluquero_id, solicitud_id, inicio, duracion_min, lugar, estado)
                VALUES (?, ?, ?, ?, 60, 'EN_INSTALACIONES', ?)
                """, dogId, groomerId, requestId, startAt, status);
        long appointmentId = this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM cita_peluqueria WHERE perro_id = ? AND peluquero_id = ?",
                Long.class,
                dogId,
                groomerId
        );
        this.jdbcTemplate.update(
                "INSERT INTO cita_servicio (cita_id, servicio_id) VALUES (?, ?)",
                appointmentId,
                serviceId
        );
        return appointmentId;
    }

    private long createIncompleteLegacyRequest(long customerCenterId, LocalDate date) {
        this.jdbcTemplate.update("""
                INSERT INTO solicitud_peluqueria
                    (centro_cliente_id, modalidad, fecha_solicitada, estado, notas)
                VALUES (?, 'EN_INSTALACIONES', ?, 'SOLICITADA', 'Solicitud heredada sin perro')
                """, customerCenterId, date);
        return this.jdbcTemplate.queryForObject(
                "SELECT MAX(id) FROM solicitud_peluqueria WHERE centro_cliente_id = ?",
                Long.class,
                customerCenterId
        );
    }

    private long centerId(String cif) {
        return this.jdbcTemplate.queryForObject(
                "SELECT id FROM centro WHERE cif = ?",
                Long.class,
                cif
        );
    }

    private String basicAuthorization(String username) {
        String credentials = username + ":admin1234";
        String encodedCredentials = Base64.getEncoder().encodeToString(
                credentials.getBytes(StandardCharsets.UTF_8)
        );
        return "Basic " + encodedCredentials;
    }
}

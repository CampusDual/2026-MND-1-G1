package com.campusdual.cd2026mnd1g1.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Registro único del trabajo de peluquería realizado para una cita.
 */
@Entity
@Table(name = "servicio_peluqueria_realizado")
public class GroomingServiceRecordEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cita_id", nullable = false, unique = true)
    private GroomingAppointmentEntity appointment;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "peluquero_id", nullable = false)
    private UserEntity groomer;

    @Column(name = "realizado_en", nullable = false)
    private LocalDateTime completedAt;

    @Column(name = "observaciones", length = 2000)
    private String observations;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public GroomingAppointmentEntity getAppointment() { return appointment; }
    public void setAppointment(GroomingAppointmentEntity appointment) { this.appointment = appointment; }
    public UserEntity getGroomer() { return groomer; }
    public void setGroomer(UserEntity groomer) { this.groomer = groomer; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public String getObservations() { return observations; }
    public void setObservations(String observations) { this.observations = observations; }
}

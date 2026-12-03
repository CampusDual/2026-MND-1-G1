package com.campusdual.cd2026mnd1g1.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(name = "auditoria_franja_actividad_comun")
public class BlockedCommonActivityAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "franja_id", nullable = false)
    private BlockedCommonActivityEntity slot;

    @Column(name = "accion", nullable = false, length = 20)
    private String action;

    @Column(name = "hora_inicio_anterior")
    private LocalTime previousStartTime;

    @Column(name = "hora_inicio_nueva")
    private LocalTime newStartTime;

    @Column(name = "hora_fin_anterior")
    private LocalTime previousEndTime;

    @Column(name = "hora_fin_nueva")
    private LocalTime newEndTime;

    @Column(name = "dias_anteriores", length = 20)
    private String previousDays;

    @Column(name = "dias_nuevos", length = 20)
    private String newDays;

    @Column(name = "motivo_anterior", length = 300)
    private String previousReason;

    @Column(name = "motivo_nuevo", length = 300)
    private String newReason;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private UserEntity changedBy;

    @Column(name = "modificado_en", nullable = false)
    private LocalDateTime changedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BlockedCommonActivityEntity getSlot() { return slot; }
    public void setSlot(BlockedCommonActivityEntity slot) { this.slot = slot; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public LocalTime getPreviousStartTime() { return previousStartTime; }
    public void setPreviousStartTime(LocalTime previousStartTime) { this.previousStartTime = previousStartTime; }
    public LocalTime getNewStartTime() { return newStartTime; }
    public void setNewStartTime(LocalTime newStartTime) { this.newStartTime = newStartTime; }
    public LocalTime getPreviousEndTime() { return previousEndTime; }
    public void setPreviousEndTime(LocalTime previousEndTime) { this.previousEndTime = previousEndTime; }
    public LocalTime getNewEndTime() { return newEndTime; }
    public void setNewEndTime(LocalTime newEndTime) { this.newEndTime = newEndTime; }
    public String getPreviousDays() { return previousDays; }
    public void setPreviousDays(String previousDays) { this.previousDays = previousDays; }
    public String getNewDays() { return newDays; }
    public void setNewDays(String newDays) { this.newDays = newDays; }
    public String getPreviousReason() { return previousReason; }
    public void setPreviousReason(String previousReason) { this.previousReason = previousReason; }
    public String getNewReason() { return newReason; }
    public void setNewReason(String newReason) { this.newReason = newReason; }
    public UserEntity getChangedBy() { return changedBy; }
    public void setChangedBy(UserEntity changedBy) { this.changedBy = changedBy; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}

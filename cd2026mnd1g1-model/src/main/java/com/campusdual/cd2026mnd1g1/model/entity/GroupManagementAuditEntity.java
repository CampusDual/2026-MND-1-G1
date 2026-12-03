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

@Entity
@Table(name = "auditoria_grupo")
public class GroupManagementAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "grupo_id", nullable = false)
    private DaycareGroupEntity group;

    @Column(name = "accion", nullable = false, length = 30)
    private String action;

    @Column(name = "nombre_anterior", length = 120)
    private String previousName;

    @Column(name = "nombre_nuevo", length = 120)
    private String newName;

    @Column(name = "sala_anterior", length = 120)
    private String previousRoom;

    @Column(name = "sala_nueva", length = 120)
    private String newRoom;

    @Column(name = "turno_anterior", length = 10)
    private String previousShift;

    @Column(name = "turno_nuevo", length = 10)
    private String newShift;

    @Column(name = "dias_anteriores", length = 20)
    private String previousDays;

    @Column(name = "dias_nuevos", length = 20)
    private String newDays;

    @Column(name = "aforo_anterior")
    private Integer previousCapacity;

    @Column(name = "aforo_nuevo")
    private Integer newCapacity;

    @Column(name = "cuidador_anterior_id")
    private Long previousCaregiverId;

    @Column(name = "cuidador_nuevo_id")
    private Long newCaregiverId;

    @Column(name = "activo_anterior")
    private Boolean previousActive;

    @Column(name = "activo_nuevo")
    private Boolean newActive;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private UserEntity changedBy;

    @Column(name = "modificado_en", nullable = false)
    private LocalDateTime changedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public DaycareGroupEntity getGroup() { return group; }
    public void setGroup(DaycareGroupEntity group) { this.group = group; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getPreviousName() { return previousName; }
    public void setPreviousName(String previousName) { this.previousName = previousName; }
    public String getNewName() { return newName; }
    public void setNewName(String newName) { this.newName = newName; }
    public String getPreviousRoom() { return previousRoom; }
    public void setPreviousRoom(String previousRoom) { this.previousRoom = previousRoom; }
    public String getNewRoom() { return newRoom; }
    public void setNewRoom(String newRoom) { this.newRoom = newRoom; }
    public String getPreviousShift() { return previousShift; }
    public void setPreviousShift(String previousShift) { this.previousShift = previousShift; }
    public String getNewShift() { return newShift; }
    public void setNewShift(String newShift) { this.newShift = newShift; }
    public String getPreviousDays() { return previousDays; }
    public void setPreviousDays(String previousDays) { this.previousDays = previousDays; }
    public String getNewDays() { return newDays; }
    public void setNewDays(String newDays) { this.newDays = newDays; }
    public Integer getPreviousCapacity() { return previousCapacity; }
    public void setPreviousCapacity(Integer previousCapacity) { this.previousCapacity = previousCapacity; }
    public Integer getNewCapacity() { return newCapacity; }
    public void setNewCapacity(Integer newCapacity) { this.newCapacity = newCapacity; }
    public Long getPreviousCaregiverId() { return previousCaregiverId; }
    public void setPreviousCaregiverId(Long previousCaregiverId) { this.previousCaregiverId = previousCaregiverId; }
    public Long getNewCaregiverId() { return newCaregiverId; }
    public void setNewCaregiverId(Long newCaregiverId) { this.newCaregiverId = newCaregiverId; }
    public Boolean getPreviousActive() { return previousActive; }
    public void setPreviousActive(Boolean previousActive) { this.previousActive = previousActive; }
    public Boolean getNewActive() { return newActive; }
    public void setNewActive(Boolean newActive) { this.newActive = newActive; }
    public UserEntity getChangedBy() { return changedBy; }
    public void setChangedBy(UserEntity changedBy) { this.changedBy = changedBy; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}

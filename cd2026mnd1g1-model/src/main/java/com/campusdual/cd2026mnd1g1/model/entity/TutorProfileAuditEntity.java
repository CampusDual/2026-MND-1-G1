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
@Table(name = "auditoria_perfil_tutor")
public class TutorProfileAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tutor_id", nullable = false)
    private TutorEntity tutor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private UserEntity changedBy;

    @Column(name = "nombre_anterior", length = 120)
    private String previousFirstName;

    @Column(name = "nombre_nuevo", length = 120)
    private String newFirstName;

    @Column(name = "apellidos_anteriores", length = 160)
    private String previousLastName;

    @Column(name = "apellidos_nuevos", length = 160)
    private String newLastName;

    @Column(name = "telefono_anterior", length = 30)
    private String previousPhone;

    @Column(name = "telefono_nuevo", length = 30)
    private String newPhone;

    @Column(name = "modificado_en", nullable = false)
    private LocalDateTime changedAt;

    public Long getId() { return id; }
    public TutorEntity getTutor() { return tutor; }
    public void setTutor(TutorEntity tutor) { this.tutor = tutor; }
    public UserEntity getChangedBy() { return changedBy; }
    public void setChangedBy(UserEntity changedBy) { this.changedBy = changedBy; }
    public String getPreviousFirstName() { return previousFirstName; }
    public void setPreviousFirstName(String previousFirstName) { this.previousFirstName = previousFirstName; }
    public String getNewFirstName() { return newFirstName; }
    public void setNewFirstName(String newFirstName) { this.newFirstName = newFirstName; }
    public String getPreviousLastName() { return previousLastName; }
    public void setPreviousLastName(String previousLastName) { this.previousLastName = previousLastName; }
    public String getNewLastName() { return newLastName; }
    public void setNewLastName(String newLastName) { this.newLastName = newLastName; }
    public String getPreviousPhone() { return previousPhone; }
    public void setPreviousPhone(String previousPhone) { this.previousPhone = previousPhone; }
    public String getNewPhone() { return newPhone; }
    public void setNewPhone(String newPhone) { this.newPhone = newPhone; }
    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }
}

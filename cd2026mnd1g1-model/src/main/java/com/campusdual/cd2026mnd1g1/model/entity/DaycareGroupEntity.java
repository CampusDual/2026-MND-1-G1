package com.campusdual.cd2026mnd1g1.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "grupo", uniqueConstraints = @UniqueConstraint(
        name = "uq_grupo_centro_nombre", columnNames = {"centro_id", "nombre"}))
public class DaycareGroupEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "centro_id", nullable = false)
    private CenterEntity center;

    @Column(name = "nombre", nullable = false, length = 120)
    private String name;

    @Column(name = "sala", length = 120)
    private String room;

    @Column(name = "capacidad_max", nullable = false)
    private Integer maxCapacity;

    @Enumerated(EnumType.STRING)
    @Column(name = "turno", length = 10)
    private DaycareShift shift;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "grupo_dia_semana", joinColumns = @JoinColumn(name = "grupo_id"))
    @Column(name = "dia_semana", nullable = false)
    @OrderColumn(name = "orden")
    private List<Integer> daysOfWeek = new ArrayList<>();

    @Column(name = "activo", nullable = false)
    private Boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cuidador_id")
    private UserEntity caregiver;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CenterEntity getCenter() { return center; }
    public void setCenter(CenterEntity center) { this.center = center; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRoom() { return room; }
    public void setRoom(String room) { this.room = room; }
    public Integer getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(Integer maxCapacity) { this.maxCapacity = maxCapacity; }
    public DaycareShift getShift() { return shift; }
    public void setShift(DaycareShift shift) { this.shift = shift; }
    public List<Integer> getDaysOfWeek() { return daysOfWeek; }
    public void setDaysOfWeek(List<Integer> daysOfWeek) {
        this.daysOfWeek = daysOfWeek == null ? new ArrayList<>() : new ArrayList<>(daysOfWeek);
    }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public UserEntity getCaregiver() { return caregiver; }
    public void setCaregiver(UserEntity caregiver) { this.caregiver = caregiver; }
}

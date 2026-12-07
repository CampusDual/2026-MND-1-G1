package com.campusdual.cd2026mnd1g1.api.dto;

import java.util.HashSet;
import java.util.Set;

public class UserDto {

    private Long id;
    private String username;
    private String firstName;
    private String lastName;
    private Boolean enabled;
    private Set<String> roles = new HashSet<>();
    private Long centerId;
    private String centerName;
    private String centerType;

    public UserDto() {
    }

    public UserDto(Long id, String username, Boolean enabled, Set<String> roles) {
        this(id, username, null, null, enabled, roles, null, null, null);
    }

    public UserDto(
            Long id,
            String username,
            Boolean enabled,
            Set<String> roles,
            Long centerId,
            String centerName,
            String centerType
    ) {
        this(id, username, null, null, enabled, roles, centerId, centerName, centerType);
    }

    public UserDto(
            Long id,
            String username,
            String firstName,
            String lastName,
            Boolean enabled,
            Set<String> roles,
            Long centerId,
            String centerName,
            String centerType
    ) {
        this.id = id;
        this.username = username;
        this.firstName = firstName;
        this.lastName = lastName;
        this.enabled = enabled;
        if (roles != null) {
            this.roles = new HashSet<>(roles);
        }
        this.centerId = centerId;
        this.centerName = centerName;
        this.centerType = centerType;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public void setRoles(Set<String> roles) {
        this.roles = roles == null ? new HashSet<>() : new HashSet<>(roles);
    }

    public Long getCenterId() { return centerId; }
    public void setCenterId(Long centerId) { this.centerId = centerId; }
    public String getCenterName() { return centerName; }
    public void setCenterName(String centerName) { this.centerName = centerName; }
    public String getCenterType() { return centerType; }
    public void setCenterType(String centerType) { this.centerType = centerType; }
}

package org.delcom.ifs25034springboot.domain.entity;

import java.io.Serializable;

/** Pengguna aplikasi: petugas KYC (USER) atau supervisor (ADMIN). */
public class User implements Identifiable<Integer>, Serializable {
    private static final long serialVersionUID = 1L;


    private Integer id;
    private String username;
    private String passwordHash;
    private String name;
    private Role role = Role.USER;
    private String photoPath;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

}

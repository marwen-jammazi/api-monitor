package com.apimonitor.auth;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String email;
    private String passwordHash;
    private boolean guest;
    private Instant createdAt = Instant.now();

    protected User() {
    }

    public User(String email, String passwordHash, boolean guest) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.guest = guest;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isGuest() { return guest; }
    public Instant getCreatedAt() { return createdAt; }

}
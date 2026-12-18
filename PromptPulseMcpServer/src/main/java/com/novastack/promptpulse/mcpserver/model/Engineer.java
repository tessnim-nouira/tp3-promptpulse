package com.novastack.promptpulse.mcpserver.model;

import jakarta.persistence.*;

@Entity
@Table(name = "engineers")
public class Engineer {

    @Id
    private Long id;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    @Column(name = "monthly_token_limit", nullable = false)
    private Long monthlyTokenLimit;

    @Column(nullable = false)
    private boolean active;

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public Long getMonthlyTokenLimit() { return monthlyTokenLimit; }
    public boolean isActive() { return active; }
}

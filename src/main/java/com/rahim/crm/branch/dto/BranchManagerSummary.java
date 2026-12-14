
package com.rahim.crm.branch.dto;

public class BranchManagerSummary {

    private Long id;
    private String name;
    private String username;
    private String email;
    private String phone;
    private boolean enabled;

    public BranchManagerSummary() {
    }

    public BranchManagerSummary(
            Long id,
            String name,
            String username,
            String email,
            String phone,
            boolean enabled
    ) {
        this.id = id;
        this.name = name;
        this.username = username;
        this.email = email;
        this.phone = phone;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isEnabled() {
        return enabled;
    }
}

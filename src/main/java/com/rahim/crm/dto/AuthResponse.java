
package com.rahim.crm.dto;

public class AuthResponse {

    private String token;
    private String tokenType;
    private String role;
    private boolean mustChangePassword;

    public AuthResponse() {
    }

    public AuthResponse(
            String token,
            String tokenType,
            String role,
            boolean mustChangePassword
    ) {
        this.token = token;
        this.tokenType = tokenType;
        this.role = role;
        this.mustChangePassword = mustChangePassword;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }
}

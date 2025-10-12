package com.ipter.dto;

import java.util.UUID;

import com.ipter.validation.PasswordComplexity;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO for admin password reset requests
 */
public class ResetPasswordRequest {
    
    private UUID userId;
    
    @NotBlank(message = "New password is required")
    @PasswordComplexity
    private String newPassword;
    
    private boolean forcePasswordChange = true;
    
    // Constructors
    public ResetPasswordRequest() {}
    
    public ResetPasswordRequest(UUID userId, String newPassword) {
        this.userId = userId;
        this.newPassword = newPassword;
    }
    
    // Getters and Setters
    public UUID getUserId() {
        return userId;
    }
    
    public void setUserId(UUID userId) {
        this.userId = userId;
    }
    
    public String getNewPassword() {
        return newPassword;
    }
    
    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }
    
    public boolean isForcePasswordChange() {
        return forcePasswordChange;
    }
    
    public void setForcePasswordChange(boolean forcePasswordChange) {
        this.forcePasswordChange = forcePasswordChange;
    }
}

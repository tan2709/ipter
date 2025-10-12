package com.ipter.service;

import com.ipter.model.PasswordHistory;
import com.ipter.repository.PasswordHistoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Service for managing password history
 * Prevents users from reusing their last 12 passwords
 */
@Service
public class PasswordHistoryService {
    
    private static final int PASSWORD_HISTORY_COUNT = 12;
    
    @Autowired
    private PasswordHistoryRepository passwordHistoryRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    /**
     * Check if a new password has been used in the last N passwords
     * @param userId User ID
     * @param newPassword New password (plain text)
     * @return true if password was used before, false otherwise
     */
    public boolean isPasswordReused(UUID userId, String newPassword) {
        List<PasswordHistory> history = passwordHistoryRepository.findByUserIdOrderByCreatedAtDesc(userId);
        
        // Check against the last N passwords
        int checkCount = Math.min(history.size(), PASSWORD_HISTORY_COUNT);
        for (int i = 0; i < checkCount; i++) {
            PasswordHistory entry = history.get(i);
            if (passwordEncoder.matches(newPassword, entry.getPasswordHash())) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Add a new password to the history
     * @param userId User ID
     * @param passwordHash Hashed password
     */
    @Transactional
    public void addPasswordToHistory(UUID userId, String passwordHash) {
        // Create new password history entry
        PasswordHistory entry = new PasswordHistory(userId, passwordHash);
        passwordHistoryRepository.save(entry);
        
        // Clean up old entries, keeping only the last N passwords
        List<PasswordHistory> allHistory = passwordHistoryRepository.findByUserIdOrderByCreatedAtDesc(userId);
        if (allHistory.size() > PASSWORD_HISTORY_COUNT) {
            // Delete entries beyond the limit
            for (int i = PASSWORD_HISTORY_COUNT; i < allHistory.size(); i++) {
                passwordHistoryRepository.delete(allHistory.get(i));
            }
        }
    }
    
    /**
     * Get the number of passwords to keep in history
     * @return Password history count
     */
    public int getPasswordHistoryCount() {
        return PASSWORD_HISTORY_COUNT;
    }
}


package com.ipter.repository;

import com.ipter.model.PasswordHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * Repository for password history management
 */
@Repository
public interface PasswordHistoryRepository extends JpaRepository<PasswordHistory, UUID> {
    
    /**
     * Find the last N password hashes for a user, ordered by creation date descending
     */
    @Query("SELECT ph FROM PasswordHistory ph WHERE ph.userId = :userId ORDER BY ph.createdAt DESC")
    List<PasswordHistory> findByUserIdOrderByCreatedAtDesc(@Param("userId") UUID userId);
    
    /**
     * Delete old password history entries for a user, keeping only the last N entries
     */
    @Query("DELETE FROM PasswordHistory ph WHERE ph.userId = :userId AND ph.id NOT IN " +
           "(SELECT ph2.id FROM PasswordHistory ph2 WHERE ph2.userId = :userId ORDER BY ph2.createdAt DESC LIMIT :keepCount)")
    void deleteOldPasswordHistory(@Param("userId") UUID userId, @Param("keepCount") int keepCount);
}


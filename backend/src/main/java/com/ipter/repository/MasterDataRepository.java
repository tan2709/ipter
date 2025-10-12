package com.ipter.repository;

import com.ipter.model.MasterData;
import com.ipter.model.Project;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Repository interface for MasterData entity
 */
@Repository
public interface MasterDataRepository extends JpaRepository<MasterData, UUID> {
    
    /**
     * Find master data by project
     */
    List<MasterData> findByProject(Project project);
    
    /**
     * Find master data by project with pagination
     */
    Page<MasterData> findByProject(Project project, Pageable pageable);
    
    /**
     * Find master data by project and container number
     */
    Optional<MasterData> findByProjectAndContainerNumber(Project project, String containerNumber);
    
    /**
     * Find master data by container number (case insensitive)
     */
    @Query("SELECT md FROM MasterData md WHERE LOWER(md.containerNumber) = LOWER(:containerNumber)")
    List<MasterData> findByContainerNumberIgnoreCase(@Param("containerNumber") String containerNumber);
    
    /**
     * Find master data by project and container number (case insensitive)
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND LOWER(md.containerNumber) = LOWER(:containerNumber)")
    Optional<MasterData> findByProjectAndContainerNumberIgnoreCase(@Param("project") Project project, 
                                                                   @Param("containerNumber") String containerNumber);
    
    /**
     * Find validated master data by project
     */
    List<MasterData> findByProjectAndIsValidated(Project project, boolean isValidated);
    
    /**
     * Find matched master data by project
     */
    List<MasterData> findByProjectAndIsMatched(Project project, boolean isMatched);
    
    /**
     * Count master data by project
     */
    long countByProject(Project project);
    
    /**
     * Count validated master data by project
     */
    long countByProjectAndIsValidated(Project project, boolean isValidated);
    
    /**
     * Count matched master data by project
     */
    long countByProjectAndIsMatched(Project project, boolean isMatched);
    
    /**
     * Find master data with multiple matches
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.matchCount > 1")
    List<MasterData> findDuplicateMatches(@Param("project") Project project);
    
    /**
     * Find unmatched master data by project
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isMatched = false")
    List<MasterData> findUnmatchedByProject(@Param("project") Project project);
    
    /**
     * Delete all master data by project
     */
    void deleteByProject(Project project);
    
    /**
     * Check if container number exists in project
     */
    boolean existsByProjectAndContainerNumber(Project project, String containerNumber);
    
    /**
     * Check if container number exists in project (case insensitive)
     */
    @Query("SELECT COUNT(md) > 0 FROM MasterData md WHERE md.project = :project AND LOWER(md.containerNumber) = LOWER(:containerNumber)")
    boolean existsByProjectAndContainerNumberIgnoreCase(@Param("project") Project project,
                                                        @Param("containerNumber") String containerNumber);

    // ===== SOFT DELETE SUPPORT =====

    /**
     * Find all active (non-deleted) master data by project
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false ORDER BY md.createdAt DESC")
    List<MasterData> findActiveByProject(@Param("project") Project project);

    /**
     * Find all active (non-deleted) master data by project with pagination
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false")
    Page<MasterData> findActiveByProject(@Param("project") Project project, Pageable pageable);

    /**
     * Find active master data by project and container number
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.containerNumber = :containerNumber AND md.isDeleted = false")
    Optional<MasterData> findActiveByProjectAndContainerNumber(@Param("project") Project project,
                                                              @Param("containerNumber") String containerNumber);

    /**
     * Find active master data by project and container number (case insensitive)
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND LOWER(md.containerNumber) = LOWER(:containerNumber) AND md.isDeleted = false")
    Optional<MasterData> findActiveByProjectAndContainerNumberIgnoreCase(@Param("project") Project project,
                                                                         @Param("containerNumber") String containerNumber);

    /**
     * Check if active container number exists in project
     */
    @Query("SELECT COUNT(md) > 0 FROM MasterData md WHERE md.project = :project AND md.containerNumber = :containerNumber AND md.isDeleted = false")
    boolean existsActiveByProjectAndContainerNumber(@Param("project") Project project,
                                                   @Param("containerNumber") String containerNumber);

    /**
     * Check if active container number exists in project (case insensitive)
     */
    @Query("SELECT COUNT(md) > 0 FROM MasterData md WHERE md.project = :project AND LOWER(md.containerNumber) = LOWER(:containerNumber) AND md.isDeleted = false")
    boolean existsActiveByProjectAndContainerNumberIgnoreCase(@Param("project") Project project,
                                                             @Param("containerNumber") String containerNumber);

    /**
     * Count active master data by project
     */
    @Query("SELECT COUNT(md) FROM MasterData md WHERE md.project = :project AND md.isDeleted = false")
    long countActiveByProject(@Param("project") Project project);

    /**
     * Find deleted master data by project
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = true ORDER BY md.deletedAt DESC")
    List<MasterData> findDeletedByProject(@Param("project") Project project);

    /**
     * Find deleted master data by project with pagination
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = true ORDER BY md.deletedAt DESC")
    Page<MasterData> findDeletedByProject(@Param("project") Project project, Pageable pageable);

    // ===== SEARCH AND FILTER METHODS =====

    /**
     * Search active master data by container number pattern
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND LOWER(md.containerNumber) LIKE LOWER(CONCAT('%', :pattern, '%')) ORDER BY md.createdAt DESC")
    List<MasterData> searchActiveByContainerNumberPattern(@Param("project") Project project,
                                                          @Param("pattern") String pattern);

    /**
     * Search active master data by container number pattern with pagination
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND LOWER(md.containerNumber) LIKE LOWER(CONCAT('%', :pattern, '%'))")
    Page<MasterData> searchActiveByContainerNumberPattern(@Param("project") Project project,
                                                          @Param("pattern") String pattern,
                                                          Pageable pageable);

    /**
     * Find active master data by validation status
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND md.isValidated = :isValidated ORDER BY md.createdAt DESC")
    List<MasterData> findActiveByProjectAndValidationStatus(@Param("project") Project project,
                                                           @Param("isValidated") boolean isValidated);

    /**
     * Find active master data by match status
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND md.isMatched = :isMatched ORDER BY md.createdAt DESC")
    List<MasterData> findActiveByProjectAndMatchStatus(@Param("project") Project project,
                                                       @Param("isMatched") boolean isMatched);

    /**
     * Find active master data with remarks
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND md.remarks IS NOT NULL AND md.remarks != '' ORDER BY md.createdAt DESC")
    List<MasterData> findActiveWithRemarks(@Param("project") Project project);

    /**
     * Find active master data created by specific user
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND md.createdBy.username = :username ORDER BY md.createdAt DESC")
    List<MasterData> findActiveByProjectAndCreatedBy(@Param("project") Project project,
                                                     @Param("username") String username);

    /**
     * Find active master data updated within date range
     */
    @Query("SELECT md FROM MasterData md WHERE md.project = :project AND md.isDeleted = false AND md.updatedAt BETWEEN :startDate AND :endDate ORDER BY md.updatedAt DESC")
    List<MasterData> findActiveByProjectAndUpdatedDateRange(@Param("project") Project project,
                                                           @Param("startDate") java.time.LocalDateTime startDate,
                                                           @Param("endDate") java.time.LocalDateTime endDate);
}

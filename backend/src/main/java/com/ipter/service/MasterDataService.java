package com.ipter.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ipter.dto.CreateMasterDataRequest;
import com.ipter.dto.MasterDataListResponse;
import com.ipter.dto.MasterDataResponse;
import com.ipter.dto.UpdateMasterDataRequest;
import com.ipter.model.MasterData;
import com.ipter.model.Project;
import com.ipter.model.User;
import com.ipter.repository.MasterDataRepository;
import com.ipter.repository.ProjectRepository;
import com.ipter.repository.UserRepository;

/**
 * Service for master data CRUD operations with audit trail and validation
 */
@Service
@Transactional
public class MasterDataService {
    
    private static final Logger logger = LoggerFactory.getLogger(MasterDataService.class);
    
    @Autowired
    private MasterDataRepository masterDataRepository;
    
    @Autowired
    private ProjectRepository projectRepository;
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private AuditService auditService;
    
    /**
     * Create a new master data entry
     */
    @PreAuthorize("hasRole('ADMINISTRATOR') or @userManagementService.canCreateProjects(authentication.name)")
    public MasterDataResponse createMasterData(CreateMasterDataRequest request, User createdBy) {
        logger.info("Creating master data for project: {} by user: {}", request.getProjectId(), createdBy.getUsername());
        
        // Validate project exists
        Project project = projectRepository.findById(request.getProjectId())
                .orElseThrow(() -> new RuntimeException("Project not found with ID: " + request.getProjectId()));
        
        // Validate container number uniqueness within project
        if (masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(project, request.getContainerNumber())) {
            throw new RuntimeException("Container number '" + request.getContainerNumber() + "' already exists in this project");
        }
        
        // Validate container number format
        validateContainerNumberFormat(request.getContainerNumber());
        
        // Create master data entity
        MasterData masterData = new MasterData(project, request.getContainerNumber(), createdBy);
        masterData.setLineNumber(request.getLineNumber());
        masterData.setPageNumber(request.getPageNumber());
        masterData.setConfidenceScore(request.getConfidenceScore());
        masterData.setRawText(request.getRawText());
        masterData.setValidated(request.getIsValidated() != null ? request.getIsValidated() : false);
        masterData.setValidationNotes(request.getValidationNotes());
        masterData.setRemarks(request.getRemarks());
        
        // Save to database
        MasterData savedMasterData = masterDataRepository.save(masterData);
        
        // Create audit log
        try {
            auditService.createAuditLog(
                new com.ipter.dto.AuditLogRequest(
                    "MASTER_DATA_CREATED",
                    "MasterData",
                    savedMasterData.getId().toString(),
                    String.format("Created master data entry: %s in project: %s",
                                savedMasterData.getContainerNumber(), project.getName())
                ),
                createdBy
            );
        } catch (Exception e) {
            logger.warn("Failed to create audit log for master data creation: {}", e.getMessage());
        }
        
        logger.info("Successfully created master data with ID: {}", savedMasterData.getId());
        return new MasterDataResponse(savedMasterData);
    }
    
    /**
     * Get master data by ID
     */
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    @Transactional(readOnly = true)
    public MasterDataResponse getMasterDataById(UUID id) {
        logger.info("Retrieving master data with ID: {}", id);
        
        MasterData masterData = masterDataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Master data not found with ID: " + id));
        
        return new MasterDataResponse(masterData);
    }
    
    /**
     * Get all active master data for a project with pagination
     */
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    @Transactional(readOnly = true)
    public MasterDataListResponse getMasterDataByProject(UUID projectId, int page, int size, String sortBy, String sortDir) {
        logger.info("Retrieving master data for project: {} (page: {}, size: {})", projectId, page, size);

        // Validate project exists
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found with ID: " + projectId));

        // Map snake_case to camelCase for field names
        String mappedSortBy = mapSortField(sortBy);

        // Create pageable with sorting
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), mappedSortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        
        // Get paginated results
        Page<MasterData> masterDataPage = masterDataRepository.findActiveByProject(project, pageable);
        
        // Convert to response DTOs
        List<MasterDataResponse> masterDataResponses = masterDataPage.getContent().stream()
                .map(MasterDataResponse::new)
                .collect(Collectors.toList());
        
        return new MasterDataListResponse(
            masterDataResponses,
            masterDataPage.getTotalElements(),
            masterDataPage.getTotalPages(),
            masterDataPage.getNumber(),
            masterDataPage.getSize()
        );
    }
    
    /**
     * Update master data entry
     */
    @PreAuthorize("hasRole('ADMINISTRATOR') or @userManagementService.canCreateProjects(authentication.name)")
    public MasterDataResponse updateMasterData(UUID id, UpdateMasterDataRequest request, User updatedBy) {
        logger.info("Updating master data with ID: {} by user: {}", id, updatedBy.getUsername());
        
        // Validate request has updates
        if (!request.hasUpdates()) {
            throw new RuntimeException("No updates provided");
        }
        
        // Find existing master data
        MasterData masterData = masterDataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Master data not found with ID: " + id));
        
        // Check if record is deleted
        if (masterData.isDeleted()) {
            throw new RuntimeException("Cannot update deleted master data");
        }
        
        // Store original values for audit
        String originalContainerNumber = masterData.getContainerNumber();
        
        // Update fields if provided
        if (request.getContainerNumber() != null) {
            // Validate uniqueness if container number is changing
            if (!request.getContainerNumber().equalsIgnoreCase(originalContainerNumber)) {
                if (masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(
                        masterData.getProject(), request.getContainerNumber())) {
                    throw new RuntimeException("Container number '" + request.getContainerNumber() + "' already exists in this project");
                }
                validateContainerNumberFormat(request.getContainerNumber());
            }
            masterData.setContainerNumber(request.getContainerNumber());
        }
        
        if (request.getLineNumber() != null) {
            masterData.setLineNumber(request.getLineNumber());
        }
        
        if (request.getPageNumber() != null) {
            masterData.setPageNumber(request.getPageNumber());
        }
        
        if (request.getConfidenceScore() != null) {
            masterData.setConfidenceScore(request.getConfidenceScore());
        }
        
        if (request.getRawText() != null) {
            masterData.setRawText(request.getRawText());
        }
        
        if (request.getIsValidated() != null) {
            masterData.setValidated(request.getIsValidated());
        }
        
        if (request.getValidationNotes() != null) {
            masterData.setValidationNotes(request.getValidationNotes());
        }
        
        if (request.getRemarks() != null) {
            masterData.setRemarks(request.getRemarks());
        }
        
        // Set audit fields
        masterData.setUpdatedBy(updatedBy);
        masterData.setUpdatedAt(LocalDateTime.now());
        
        // Save to database
        MasterData savedMasterData = masterDataRepository.save(masterData);
        
        // Create audit log
        try {
            auditService.createAuditLog(
                new com.ipter.dto.AuditLogRequest(
                    "MASTER_DATA_UPDATED",
                    "MasterData",
                    savedMasterData.getId().toString(),
                    String.format("Updated master data entry: %s (was: %s) in project: %s",
                                savedMasterData.getContainerNumber(), originalContainerNumber,
                                savedMasterData.getProject().getName())
                ),
                updatedBy
            );
        } catch (Exception e) {
            logger.warn("Failed to create audit log for master data update: {}", e.getMessage());
        }
        
        logger.info("Successfully updated master data with ID: {}", savedMasterData.getId());
        return new MasterDataResponse(savedMasterData);
    }

    /**
     * Soft delete master data entry
     */
    @PreAuthorize("hasRole('ADMINISTRATOR') or @userManagementService.canCreateProjects(authentication.name)")
    public void deleteMasterData(UUID id, User deletedBy) {
        logger.info("Soft deleting master data with ID: {} by user: {}", id, deletedBy.getUsername());

        // Find existing master data
        MasterData masterData = masterDataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Master data not found with ID: " + id));

        // Check if already deleted
        if (masterData.isDeleted()) {
            throw new RuntimeException("Master data is already deleted");
        }

        // Store original values for audit
        String containerNumber = masterData.getContainerNumber();
        String projectName = masterData.getProject().getName();

        // Soft delete
        masterData.softDelete(deletedBy);

        // Save to database
        masterDataRepository.save(masterData);

        // Create audit log
        try {
            auditService.createAuditLog(
                new com.ipter.dto.AuditLogRequest(
                    "MASTER_DATA_DELETED",
                    "MasterData",
                    masterData.getId().toString(),
                    String.format("Soft deleted master data entry: %s in project: %s",
                                containerNumber, projectName)
                ),
                deletedBy
            );
        } catch (Exception e) {
            logger.warn("Failed to create audit log for master data deletion: {}", e.getMessage());
        }

        logger.info("Successfully soft deleted master data with ID: {}", id);
    }

    /**
     * Restore soft deleted master data entry
     */
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public MasterDataResponse restoreMasterData(UUID id, User restoredBy) {
        logger.info("Restoring master data with ID: {} by user: {}", id, restoredBy.getUsername());

        // Find existing master data
        MasterData masterData = masterDataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Master data not found with ID: " + id));

        // Check if not deleted
        if (!masterData.isDeleted()) {
            throw new RuntimeException("Master data is not deleted");
        }

        // Check for uniqueness conflicts before restoring
        if (masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(
                masterData.getProject(), masterData.getContainerNumber())) {
            throw new RuntimeException("Cannot restore: Container number '" + masterData.getContainerNumber() +
                                     "' already exists in this project");
        }

        // Store values for audit
        String containerNumber = masterData.getContainerNumber();
        String projectName = masterData.getProject().getName();

        // Restore
        masterData.restore(restoredBy);

        // Save to database
        MasterData savedMasterData = masterDataRepository.save(masterData);

        // Create audit log
        try {
            auditService.createAuditLog(
                new com.ipter.dto.AuditLogRequest(
                    "MASTER_DATA_RESTORED",
                    "MasterData",
                    savedMasterData.getId().toString(),
                    String.format("Restored master data entry: %s in project: %s",
                                containerNumber, projectName)
                ),
                restoredBy
            );
        } catch (Exception e) {
            logger.warn("Failed to create audit log for master data restoration: {}", e.getMessage());
        }

        logger.info("Successfully restored master data with ID: {}", id);
        return new MasterDataResponse(savedMasterData);
    }

    /**
     * Permanently delete master data entry (hard delete)
     */
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public void permanentlyDeleteMasterData(UUID id, User deletedBy) {
        logger.info("Permanently deleting master data with ID: {} by user: {}", id, deletedBy.getUsername());

        // Find existing master data
        MasterData masterData = masterDataRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Master data not found with ID: " + id));

        // Store values for audit
        String containerNumber = masterData.getContainerNumber();
        String projectName = masterData.getProject().getName();

        // Permanently delete
        masterDataRepository.delete(masterData);

        // Create audit log
        try {
            auditService.createAuditLog(
                new com.ipter.dto.AuditLogRequest(
                    "MASTER_DATA_PERMANENTLY_DELETED",
                    "MasterData",
                    id.toString(),
                    String.format("Permanently deleted master data entry: %s in project: %s",
                                containerNumber, projectName)
                ),
                deletedBy
            );
        } catch (Exception e) {
            logger.warn("Failed to create audit log for permanent master data deletion: {}", e.getMessage());
        }

        logger.info("Successfully permanently deleted master data with ID: {}", id);
    }

    /**
     * Search master data by container number pattern
     */
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    @Transactional(readOnly = true)
    public MasterDataListResponse searchMasterData(UUID projectId, String searchPattern,
                                                  int page, int size, String sortBy, String sortDir) {
        logger.info("Searching master data for project: {} with pattern: {}", projectId, searchPattern);

        // Validate project exists
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found with ID: " + projectId));

        // Map snake_case to camelCase for field names
        String mappedSortBy = mapSortField(sortBy);

        // Create pageable with sorting
        Sort sort = Sort.by(Sort.Direction.fromString(sortDir), mappedSortBy);
        Pageable pageable = PageRequest.of(page, size, sort);

        // Search with pattern
        Page<MasterData> masterDataPage = masterDataRepository.searchActiveByContainerNumberPattern(
            project, searchPattern, pageable);

        // Convert to response DTOs
        List<MasterDataResponse> masterDataResponses = masterDataPage.getContent().stream()
                .map(MasterDataResponse::new)
                .collect(Collectors.toList());

        return new MasterDataListResponse(
            masterDataResponses,
            masterDataPage.getTotalElements(),
            masterDataPage.getTotalPages(),
            masterDataPage.getNumber(),
            masterDataPage.getSize()
        );
    }

    /**
     * Get master data statistics for a project
     */
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    @Transactional(readOnly = true)
    public MasterDataStatistics getMasterDataStatistics(UUID projectId) {
        logger.info("Getting master data statistics for project: {}", projectId);

        // Validate project exists
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found with ID: " + projectId));

        long totalActive = masterDataRepository.countActiveByProject(project);
        long totalValidated = masterDataRepository.countByProjectAndIsValidated(project, true);
        long totalMatched = masterDataRepository.countByProjectAndIsMatched(project, true);
        long totalWithRemarks = masterDataRepository.findActiveWithRemarks(project).size();

        return new MasterDataStatistics(totalActive, totalValidated, totalMatched, totalWithRemarks);
    }

    /**
     * Validate container number format
     */
    private void validateContainerNumberFormat(String containerNumber) {
        if (containerNumber == null || containerNumber.trim().isEmpty()) {
            throw new RuntimeException("Container number cannot be empty");
        }

        String trimmed = containerNumber.trim();

        // Basic format validation - adjust according to your business rules
        if (trimmed.length() < 3 || trimmed.length() > 100) {
            throw new RuntimeException("Container number must be between 3 and 100 characters");
        }

        // Check for invalid characters (adjust as needed)
        if (!trimmed.matches("^[A-Za-z0-9\\-_\\s]+$")) {
            throw new RuntimeException("Container number contains invalid characters. Only letters, numbers, hyphens, underscores, and spaces are allowed");
        }
    }

    /**
     * Inner class for master data statistics
     */
    public static class MasterDataStatistics {
        private final long totalActive;
        private final long totalValidated;
        private final long totalMatched;
        private final long totalWithRemarks;

        public MasterDataStatistics(long totalActive, long totalValidated, long totalMatched, long totalWithRemarks) {
            this.totalActive = totalActive;
            this.totalValidated = totalValidated;
            this.totalMatched = totalMatched;
            this.totalWithRemarks = totalWithRemarks;
        }

        public long getTotalActive() { return totalActive; }
        public long getTotalValidated() { return totalValidated; }
        public long getTotalMatched() { return totalMatched; }
        public long getTotalWithRemarks() { return totalWithRemarks; }
    }

    /**
     * Map frontend snake_case field names to backend camelCase field names
     */
    private String mapSortField(String sortBy) {
        switch (sortBy) {
            case "created_at":
                return "createdAt";
            case "updated_at":
                return "updatedAt";
            case "deleted_at":
                return "deletedAt";
            case "container_number":
                return "containerNumber";
            case "is_validated":
                return "isValidated";
            case "is_matched":
                return "isMatched";
            case "is_deleted":
                return "isDeleted";
            case "match_count":
                return "matchCount";
            case "confidence_score":
                return "confidenceScore";
            case "line_number":
                return "lineNumber";
            case "page_number":
                return "pageNumber";
            case "validation_notes":
                return "validationNotes";
            case "raw_text":
                return "rawText";
            default:
                // Return as-is if no mapping found (already camelCase)
                return sortBy;
        }
    }
}

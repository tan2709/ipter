package com.ipter.controller;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ipter.dto.CreateMasterDataRequest;
import com.ipter.dto.MasterDataListResponse;
import com.ipter.dto.MasterDataResponse;
import com.ipter.dto.UpdateMasterDataRequest;
import com.ipter.model.User;
import com.ipter.service.MasterDataService;
import com.ipter.service.UserManagementService;

import jakarta.validation.Valid;

/**
 * REST controller for master data CRUD operations
 */
@RestController
@RequestMapping("/master-data")
@CrossOrigin(origins = "*", maxAge = 3600)
public class MasterDataController {
    
    private static final Logger logger = LoggerFactory.getLogger(MasterDataController.class);
    
    @Autowired
    private MasterDataService masterDataService;
    
    @Autowired
    private UserManagementService userManagementService;
    
    /**
     * Create a new master data entry
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRATOR') or @userManagementService.canCreateProjects(authentication.name)")
    public ResponseEntity<?> createMasterData(@Valid @RequestBody CreateMasterDataRequest request,
                                             Authentication authentication) {
        try {
            logger.info("Creating master data for project: {} by user: {}", 
                       request.getProjectId(), authentication.getName());
            
            User currentUser = userManagementService.findByLoginId(authentication.getName());
            MasterDataResponse response = masterDataService.createMasterData(request, currentUser);
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data created successfully");
            result.put("data", response);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error creating master data: {}", e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Get master data by ID
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<?> getMasterDataById(@PathVariable UUID id) {
        try {
            logger.info("Retrieving master data with ID: {}", id);
            
            MasterDataResponse response = masterDataService.getMasterDataById(id);
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data retrieved successfully");
            result.put("data", response);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error retrieving master data {}: {}", id, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Get all master data for a project with pagination
     */
    @GetMapping("/project/{projectId}")
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<?> getMasterDataByProject(
            @PathVariable UUID projectId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        try {
            logger.info("Retrieving master data for project: {} (page: {}, size: {})", 
                       projectId, page, size);
            
            MasterDataListResponse response = masterDataService.getMasterDataByProject(
                projectId, page, size, sortBy, sortDir);
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data retrieved successfully");
            result.put("data", response);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error retrieving master data for project {}: {}", projectId, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Search master data by container number pattern
     */
    @GetMapping("/project/{projectId}/search")
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<?> searchMasterData(
            @PathVariable UUID projectId,
            @RequestParam String pattern,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        try {
            logger.info("Searching master data for project: {} with pattern: {}", projectId, pattern);
            
            MasterDataListResponse response = masterDataService.searchMasterData(
                projectId, pattern, page, size, sortBy, sortDir);
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data search completed successfully");
            result.put("data", response);
            result.put("search_pattern", pattern);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error searching master data for project {}: {}", projectId, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Update master data entry
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR') or @userManagementService.canCreateProjects(authentication.name)")
    public ResponseEntity<?> updateMasterData(@PathVariable UUID id,
                                             @Valid @RequestBody UpdateMasterDataRequest request,
                                             Authentication authentication) {
        try {
            logger.info("Updating master data with ID: {} by user: {}", id, authentication.getName());
            
            User currentUser = userManagementService.findByLoginId(authentication.getName());
            MasterDataResponse response = masterDataService.updateMasterData(id, request, currentUser);
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data updated successfully");
            result.put("data", response);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error updating master data {}: {}", id, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Soft delete master data entry
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR') or @userManagementService.canCreateProjects(authentication.name)")
    public ResponseEntity<?> deleteMasterData(@PathVariable UUID id, Authentication authentication) {
        try {
            logger.info("Deleting master data with ID: {} by user: {}", id, authentication.getName());
            
            User currentUser = userManagementService.findByLoginId(authentication.getName());
            masterDataService.deleteMasterData(id, currentUser);
            
            Map<String, String> result = new HashMap<>();
            result.put("message", "Master data deleted successfully");
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error deleting master data {}: {}", id, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Restore soft deleted master data entry
     */
    @PostMapping("/{id}/restore")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<?> restoreMasterData(@PathVariable UUID id, Authentication authentication) {
        try {
            logger.info("Restoring master data with ID: {} by user: {}", id, authentication.getName());
            
            User currentUser = userManagementService.findByLoginId(authentication.getName());
            MasterDataResponse response = masterDataService.restoreMasterData(id, currentUser);
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data restored successfully");
            result.put("data", response);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error restoring master data {}: {}", id, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
    
    /**
     * Permanently delete master data entry (hard delete)
     */
    @DeleteMapping("/{id}/permanent")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<?> permanentlyDeleteMasterData(@PathVariable UUID id, Authentication authentication) {
        try {
            logger.info("Permanently deleting master data with ID: {} by user: {}", id, authentication.getName());
            
            User currentUser = userManagementService.findByLoginId(authentication.getName());
            masterDataService.permanentlyDeleteMasterData(id, currentUser);
            
            Map<String, String> result = new HashMap<>();
            result.put("message", "Master data permanently deleted successfully");
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error permanently deleting master data {}: {}", id, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }

    /**
     * Get master data statistics for a project
     */
    @GetMapping("/project/{projectId}/statistics")
    @PreAuthorize("hasRole('USER') or hasRole('REVIEWER') or hasRole('ADMINISTRATOR')")
    public ResponseEntity<?> getMasterDataStatistics(@PathVariable UUID projectId) {
        try {
            logger.info("Getting master data statistics for project: {}", projectId);

            MasterDataService.MasterDataStatistics statistics = masterDataService.getMasterDataStatistics(projectId);

            Map<String, Object> result = new HashMap<>();
            result.put("message", "Master data statistics retrieved successfully");
            result.put("data", statistics);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error getting master data statistics for project {}: {}", projectId, e.getMessage());
            Map<String, String> error = new HashMap<>();
            error.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(error);
        }
    }
}

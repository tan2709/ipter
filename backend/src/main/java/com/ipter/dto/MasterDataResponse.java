package com.ipter.dto;

import java.time.LocalDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ipter.model.MasterData;

/**
 * DTO for MasterData response
 */
public class MasterDataResponse {
    
    private UUID id;
    
    @JsonProperty("project_id")
    private UUID projectId;
    
    @JsonProperty("project_name")
    private String projectName;
    
    @JsonProperty("container_number")
    private String containerNumber;
    
    @JsonProperty("line_number")
    private Integer lineNumber;
    
    @JsonProperty("page_number")
    private Integer pageNumber;
    
    @JsonProperty("confidence_score")
    private Double confidenceScore;
    
    @JsonProperty("raw_text")
    private String rawText;
    
    @JsonProperty("is_validated")
    private boolean isValidated;
    
    @JsonProperty("validation_notes")
    private String validationNotes;
    
    @JsonProperty("is_matched")
    private boolean isMatched;
    
    @JsonProperty("match_count")
    private int matchCount;
    
    private String remarks;
    
    @JsonProperty("is_deleted")
    private boolean isDeleted;
    
    @JsonProperty("deleted_at")
    private LocalDateTime deletedAt;
    
    @JsonProperty("deleted_by")
    private String deletedBy;
    
    @JsonProperty("created_by")
    private String createdBy;
    
    @JsonProperty("updated_by")
    private String updatedBy;
    
    @JsonProperty("created_at")
    private LocalDateTime createdAt;
    
    @JsonProperty("updated_at")
    private LocalDateTime updatedAt;
    
    // Constructors
    public MasterDataResponse() {}
    
    public MasterDataResponse(MasterData masterData) {
        this.id = masterData.getId();
        this.projectId = masterData.getProject().getId();
        this.projectName = masterData.getProject().getName();
        this.containerNumber = masterData.getContainerNumber();
        this.lineNumber = masterData.getLineNumber();
        this.pageNumber = masterData.getPageNumber();
        this.confidenceScore = masterData.getConfidenceScore();
        this.rawText = masterData.getRawText();
        this.isValidated = masterData.isValidated();
        this.validationNotes = masterData.getValidationNotes();
        this.isMatched = masterData.isMatched();
        this.matchCount = masterData.getMatchCount();
        this.remarks = masterData.getRemarks();
        this.isDeleted = masterData.isDeleted();
        this.deletedAt = masterData.getDeletedAt();
        this.deletedBy = masterData.getDeletedBy() != null ? masterData.getDeletedBy().getUsername() : null;
        this.createdBy = masterData.getCreatedBy() != null ? masterData.getCreatedBy().getUsername() : null;
        this.updatedBy = masterData.getUpdatedBy() != null ? masterData.getUpdatedBy().getUsername() : null;
        this.createdAt = masterData.getCreatedAt();
        this.updatedAt = masterData.getUpdatedAt();
    }
    
    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    
    public String getProjectName() { return projectName; }
    public void setProjectName(String projectName) { this.projectName = projectName; }
    
    public String getContainerNumber() { return containerNumber; }
    public void setContainerNumber(String containerNumber) { this.containerNumber = containerNumber; }
    
    public Integer getLineNumber() { return lineNumber; }
    public void setLineNumber(Integer lineNumber) { this.lineNumber = lineNumber; }
    
    public Integer getPageNumber() { return pageNumber; }
    public void setPageNumber(Integer pageNumber) { this.pageNumber = pageNumber; }
    
    public Double getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(Double confidenceScore) { this.confidenceScore = confidenceScore; }
    
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
    
    public boolean isValidated() { return isValidated; }
    public void setValidated(boolean validated) { isValidated = validated; }
    
    public String getValidationNotes() { return validationNotes; }
    public void setValidationNotes(String validationNotes) { this.validationNotes = validationNotes; }
    
    public boolean isMatched() { return isMatched; }
    public void setMatched(boolean matched) { isMatched = matched; }
    
    public int getMatchCount() { return matchCount; }
    public void setMatchCount(int matchCount) { this.matchCount = matchCount; }
    
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
    
    public boolean isDeleted() { return isDeleted; }
    public void setDeleted(boolean deleted) { isDeleted = deleted; }
    
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    
    public String getDeletedBy() { return deletedBy; }
    public void setDeletedBy(String deletedBy) { this.deletedBy = deletedBy; }
    
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}

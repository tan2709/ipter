package com.ipter.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTO for creating new master data entries
 */
public class CreateMasterDataRequest {
    
    @NotNull(message = "Project ID is required")
    @JsonProperty("project_id")
    private UUID projectId;
    
    @NotBlank(message = "Container number is required")
    @Size(max = 100, message = "Container number cannot exceed 100 characters")
    @JsonProperty("container_number")
    private String containerNumber;
    
    @JsonProperty("line_number")
    private Integer lineNumber;
    
    @JsonProperty("page_number")
    private Integer pageNumber;
    
    @JsonProperty("confidence_score")
    private Double confidenceScore;
    
    @Size(max = 10000, message = "Raw text cannot exceed 10000 characters")
    @JsonProperty("raw_text")
    private String rawText;
    
    @JsonProperty("is_validated")
    private Boolean isValidated = false;
    
    @Size(max = 2000, message = "Validation notes cannot exceed 2000 characters")
    @JsonProperty("validation_notes")
    private String validationNotes;
    
    @Size(max = 2000, message = "Remarks cannot exceed 2000 characters")
    private String remarks;
    
    // Constructors
    public CreateMasterDataRequest() {}
    
    public CreateMasterDataRequest(UUID projectId, String containerNumber) {
        this.projectId = projectId;
        this.containerNumber = containerNumber;
    }
    
    // Getters and Setters
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    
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
    
    public Boolean getIsValidated() { return isValidated; }
    public void setIsValidated(Boolean isValidated) { this.isValidated = isValidated; }
    
    public String getValidationNotes() { return validationNotes; }
    public void setValidationNotes(String validationNotes) { this.validationNotes = validationNotes; }
    
    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }
}

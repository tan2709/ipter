package com.ipter.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Size;

/**
 * DTO for updating existing master data entries
 */
public class UpdateMasterDataRequest {
    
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
    private Boolean isValidated;
    
    @Size(max = 2000, message = "Validation notes cannot exceed 2000 characters")
    @JsonProperty("validation_notes")
    private String validationNotes;
    
    @Size(max = 2000, message = "Remarks cannot exceed 2000 characters")
    private String remarks;
    
    // Constructors
    public UpdateMasterDataRequest() {}
    
    // Getters and Setters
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
    
    /**
     * Check if any field is set for update
     */
    public boolean hasUpdates() {
        return containerNumber != null || 
               lineNumber != null || 
               pageNumber != null || 
               confidenceScore != null || 
               rawText != null || 
               isValidated != null || 
               validationNotes != null || 
               remarks != null;
    }
}

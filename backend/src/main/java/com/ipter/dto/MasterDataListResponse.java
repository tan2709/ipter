package com.ipter.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO for paginated master data list response
 */
public class MasterDataListResponse {
    
    private List<MasterDataResponse> data;
    
    @JsonProperty("total_elements")
    private long totalElements;
    
    @JsonProperty("total_pages")
    private int totalPages;
    
    @JsonProperty("current_page")
    private int currentPage;
    
    @JsonProperty("page_size")
    private int pageSize;
    
    @JsonProperty("has_next")
    private boolean hasNext;
    
    @JsonProperty("has_previous")
    private boolean hasPrevious;
    
    // Constructors
    public MasterDataListResponse() {}
    
    public MasterDataListResponse(List<MasterDataResponse> data, long totalElements, 
                                 int totalPages, int currentPage, int pageSize) {
        this.data = data;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
        this.currentPage = currentPage;
        this.pageSize = pageSize;
        this.hasNext = currentPage < totalPages - 1;
        this.hasPrevious = currentPage > 0;
    }
    
    // Getters and Setters
    public List<MasterDataResponse> getData() { return data; }
    public void setData(List<MasterDataResponse> data) { this.data = data; }
    
    public long getTotalElements() { return totalElements; }
    public void setTotalElements(long totalElements) { this.totalElements = totalElements; }
    
    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }
    
    public int getCurrentPage() { return currentPage; }
    public void setCurrentPage(int currentPage) { this.currentPage = currentPage; }
    
    public int getPageSize() { return pageSize; }
    public void setPageSize(int pageSize) { this.pageSize = pageSize; }
    
    public boolean isHasNext() { return hasNext; }
    public void setHasNext(boolean hasNext) { this.hasNext = hasNext; }
    
    public boolean isHasPrevious() { return hasPrevious; }
    public void setHasPrevious(boolean hasPrevious) { this.hasPrevious = hasPrevious; }
}

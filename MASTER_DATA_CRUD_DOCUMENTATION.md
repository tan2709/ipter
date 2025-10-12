# Master Data CRUD Operations Documentation

## Overview

This document describes the comprehensive CRUD (Create, Read, Update, Delete) operations implemented for serial number management in the master data system. The implementation includes proper validation, audit logging, soft delete functionality, and remarks management.

## Features Implemented

### 1. **Create Serial Numbers**
- Add new serial number entries to the master data
- Support for descriptive remarks/comments
- Automatic validation for format and uniqueness
- Audit trail logging for creation events

### 2. **Read Serial Numbers**
- Retrieve individual serial numbers by ID
- List all serial numbers for a project with pagination
- Search serial numbers by pattern matching
- Get statistics and summary information

### 3. **Update Serial Numbers**
- Modify existing serial number records
- Update both serial number values and associated remarks
- Validation for uniqueness when changing serial numbers
- Audit trail logging for update events

### 4. **Delete Serial Numbers**
- Soft delete functionality to maintain historical records
- Hard delete option for administrators
- Restore capability for soft-deleted records
- Audit trail logging for all deletion events

### 5. **Remarks Management**
- Add, edit, and view remarks/comments for each serial number
- Support for up to 2000 characters per remark
- Track who added/modified remarks and when

## Database Schema Changes

### Enhanced MasterData Entity
```java
// New fields added to MasterData entity:
- String remarks (up to 2000 characters)
- boolean isDeleted (soft delete flag)
- LocalDateTime deletedAt
- User deletedBy
- User createdBy
- User updatedBy
```

## API Endpoints

### Base URL: `/api/master-data`

#### 1. Create Master Data
- **POST** `/master-data`
- **Security**: ADMINISTRATOR or users with project creation permissions
- **Request Body**: `CreateMasterDataRequest`
- **Response**: `MasterDataResponse`

#### 2. Get Master Data by ID
- **GET** `/master-data/{id}`
- **Security**: USER, REVIEWER, or ADMINISTRATOR
- **Response**: `MasterDataResponse`

#### 3. Get Master Data by Project (Paginated)
- **GET** `/master-data/project/{projectId}`
- **Security**: USER, REVIEWER, or ADMINISTRATOR
- **Query Parameters**: `page`, `size`, `sortBy`, `sortDir`
- **Response**: `MasterDataListResponse`

#### 4. Search Master Data
- **GET** `/master-data/project/{projectId}/search`
- **Security**: USER, REVIEWER, or ADMINISTRATOR
- **Query Parameters**: `pattern`, `page`, `size`, `sortBy`, `sortDir`
- **Response**: `MasterDataListResponse`

#### 5. Update Master Data
- **PUT** `/master-data/{id}`
- **Security**: ADMINISTRATOR or users with project creation permissions
- **Request Body**: `UpdateMasterDataRequest`
- **Response**: `MasterDataResponse`

#### 6. Soft Delete Master Data
- **DELETE** `/master-data/{id}`
- **Security**: ADMINISTRATOR or users with project creation permissions
- **Response**: Success message

#### 7. Restore Master Data
- **POST** `/master-data/{id}/restore`
- **Security**: ADMINISTRATOR only
- **Response**: `MasterDataResponse`

#### 8. Permanently Delete Master Data
- **DELETE** `/master-data/{id}/permanent`
- **Security**: ADMINISTRATOR only
- **Response**: Success message

#### 9. Get Statistics
- **GET** `/master-data/project/{projectId}/statistics`
- **Security**: USER, REVIEWER, or ADMINISTRATOR
- **Response**: `MasterDataStatistics`

## Data Transfer Objects (DTOs)

### CreateMasterDataRequest
```typescript
{
  project_id: string;
  container_number: string;
  line_number?: number;
  page_number?: number;
  confidence_score?: number;
  raw_text?: string;
  is_validated?: boolean;
  validation_notes?: string;
  remarks?: string;
}
```

### UpdateMasterDataRequest
```typescript
{
  container_number?: string;
  line_number?: number;
  page_number?: number;
  confidence_score?: number;
  raw_text?: string;
  is_validated?: boolean;
  validation_notes?: string;
  remarks?: string;
}
```

### MasterDataResponse
```typescript
{
  id: string;
  project_id: string;
  project_name: string;
  container_number: string;
  line_number?: number;
  page_number?: number;
  confidence_score?: number;
  raw_text?: string;
  is_validated: boolean;
  validation_notes?: string;
  is_matched: boolean;
  match_count: number;
  remarks?: string;
  is_deleted: boolean;
  deleted_at?: string;
  deleted_by?: string;
  created_by?: string;
  updated_by?: string;
  created_at: string;
  updated_at: string;
}
```

## Validation Rules

### Serial Number Format Validation
- Must be between 3 and 100 characters
- Only letters, numbers, hyphens, underscores, and spaces allowed
- Cannot be empty or null

### Uniqueness Validation
- Serial numbers must be unique within a project (case-insensitive)
- Validation occurs on creation and when updating serial number value
- Soft-deleted records don't conflict with new records

### Business Rules
- Cannot update deleted records
- Cannot restore if serial number conflicts with existing active record
- Only administrators can perform hard deletes and restores

## Audit Logging

All CRUD operations are automatically logged with the following actions:
- `MASTER_DATA_CREATED`
- `MASTER_DATA_UPDATED`
- `MASTER_DATA_DELETED` (soft delete)
- `MASTER_DATA_RESTORED`
- `MASTER_DATA_PERMANENTLY_DELETED`

Each audit log includes:
- User who performed the action
- Timestamp
- Entity details
- Description of changes made

## Error Handling

### Common Error Responses
- **400 Bad Request**: Validation errors, business rule violations
- **401 Unauthorized**: Authentication required
- **403 Forbidden**: Insufficient permissions
- **404 Not Found**: Resource not found
- **409 Conflict**: Uniqueness constraint violations

### Error Response Format
```json
{
  "error": "Detailed error message"
}
```

## Frontend Integration

The frontend API service (`frontend/src/services/api.ts`) has been updated with:
- Complete TypeScript interfaces for all DTOs
- Methods for all CRUD operations
- Proper error handling and response typing
- Support for pagination and search functionality

## Security Considerations

- All endpoints require authentication
- Role-based access control implemented
- Sensitive operations (delete, restore) restricted to administrators
- Audit trail maintains accountability
- Soft delete preserves data integrity

## Performance Considerations

- Pagination implemented for large datasets
- Database indexes on frequently queried fields
- Soft delete queries filter out deleted records by default
- Search functionality uses pattern matching with proper indexing

## Testing Recommendations

1. **Unit Tests**: Test service layer validation and business logic
2. **Integration Tests**: Test API endpoints with various scenarios
3. **Security Tests**: Verify role-based access controls
4. **Performance Tests**: Test pagination and search with large datasets
5. **Audit Tests**: Verify audit logging for all operations

## Migration Notes

- New database columns added to `master_data` table
- Existing data remains unchanged
- New fields default to appropriate values
- Backward compatibility maintained for existing functionality

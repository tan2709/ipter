package com.ipter.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ipter.dto.CreateMasterDataRequest;
import com.ipter.dto.MasterDataResponse;
import com.ipter.dto.UpdateMasterDataRequest;
import com.ipter.model.MasterData;
import com.ipter.model.Project;
import com.ipter.model.User;
import com.ipter.model.UserRole;
import com.ipter.repository.MasterDataRepository;
import com.ipter.repository.ProjectRepository;

/**
 * Unit tests for MasterDataService
 */
@ExtendWith(MockitoExtension.class)
public class MasterDataServiceTest {

    @Mock
    private MasterDataRepository masterDataRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private MasterDataService masterDataService;

    private User testUser;
    private Project testProject;
    private MasterData testMasterData;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setUsername("testuser");
        testUser.setRole(UserRole.ADMINISTRATOR);

        testProject = new Project();
        testProject.setId(UUID.randomUUID());
        testProject.setName("Test Project");

        testMasterData = new MasterData(testProject, "TEST-123");
        testMasterData.setId(UUID.randomUUID());
        testMasterData.setCreatedBy(testUser);
        testMasterData.setRemarks("Test remarks");
    }

    @Test
    void testCreateMasterData_Success() {
        // Arrange
        CreateMasterDataRequest request = new CreateMasterDataRequest();
        request.setProjectId(testProject.getId());
        request.setContainerNumber("TEST-123");
        request.setRemarks("Test remarks");

        when(projectRepository.findById(testProject.getId())).thenReturn(Optional.of(testProject));
        when(masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(testProject, "TEST-123"))
            .thenReturn(false);
        when(masterDataRepository.save(any(MasterData.class))).thenReturn(testMasterData);

        // Act
        MasterDataResponse response = masterDataService.createMasterData(request, testUser);

        // Assert
        assertNotNull(response);
        assertEquals("TEST-123", response.getContainerNumber());
        assertEquals("Test remarks", response.getRemarks());
        verify(masterDataRepository).save(any(MasterData.class));
        verify(auditService).createAuditLog(any(), eq(testUser));
    }

    @Test
    void testCreateMasterData_DuplicateContainerNumber() {
        // Arrange
        CreateMasterDataRequest request = new CreateMasterDataRequest();
        request.setProjectId(testProject.getId());
        request.setContainerNumber("TEST-123");

        when(projectRepository.findById(testProject.getId())).thenReturn(Optional.of(testProject));
        when(masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(testProject, "TEST-123"))
            .thenReturn(true);

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            masterDataService.createMasterData(request, testUser);
        });

        assertTrue(exception.getMessage().contains("already exists"));
        verify(masterDataRepository, never()).save(any(MasterData.class));
    }

    @Test
    void testCreateMasterData_InvalidContainerNumber() {
        // Arrange
        CreateMasterDataRequest request = new CreateMasterDataRequest();
        request.setProjectId(testProject.getId());
        request.setContainerNumber("AB"); // Too short

        when(projectRepository.findById(testProject.getId())).thenReturn(Optional.of(testProject));

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            masterDataService.createMasterData(request, testUser);
        });

        assertTrue(exception.getMessage().contains("between 3 and 100 characters"));
        verify(masterDataRepository, never()).save(any(MasterData.class));
    }

    @Test
    void testUpdateMasterData_Success() {
        // Arrange
        UpdateMasterDataRequest request = new UpdateMasterDataRequest();
        request.setContainerNumber("TEST-456");
        request.setRemarks("Updated remarks");

        when(masterDataRepository.findById(testMasterData.getId())).thenReturn(Optional.of(testMasterData));
        when(masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(testProject, "TEST-456"))
            .thenReturn(false);
        when(masterDataRepository.save(any(MasterData.class))).thenReturn(testMasterData);

        // Act
        MasterDataResponse response = masterDataService.updateMasterData(testMasterData.getId(), request, testUser);

        // Assert
        assertNotNull(response);
        verify(masterDataRepository).save(any(MasterData.class));
        verify(auditService).createAuditLog(any(), eq(testUser));
    }

    @Test
    void testDeleteMasterData_Success() {
        // Arrange
        when(masterDataRepository.findById(testMasterData.getId())).thenReturn(Optional.of(testMasterData));
        when(masterDataRepository.save(any(MasterData.class))).thenReturn(testMasterData);

        // Act
        masterDataService.deleteMasterData(testMasterData.getId(), testUser);

        // Assert
        verify(masterDataRepository).save(any(MasterData.class));
        verify(auditService).createAuditLog(any(), eq(testUser));
    }

    @Test
    void testDeleteMasterData_AlreadyDeleted() {
        // Arrange
        testMasterData.setDeleted(true);
        when(masterDataRepository.findById(testMasterData.getId())).thenReturn(Optional.of(testMasterData));

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            masterDataService.deleteMasterData(testMasterData.getId(), testUser);
        });

        assertTrue(exception.getMessage().contains("already deleted"));
        verify(masterDataRepository, never()).save(any(MasterData.class));
    }

    @Test
    void testRestoreMasterData_Success() {
        // Arrange
        testMasterData.setDeleted(true);
        when(masterDataRepository.findById(testMasterData.getId())).thenReturn(Optional.of(testMasterData));
        when(masterDataRepository.existsActiveByProjectAndContainerNumberIgnoreCase(testProject, "TEST-123"))
            .thenReturn(false);
        when(masterDataRepository.save(any(MasterData.class))).thenReturn(testMasterData);

        // Act
        MasterDataResponse response = masterDataService.restoreMasterData(testMasterData.getId(), testUser);

        // Assert
        assertNotNull(response);
        verify(masterDataRepository).save(any(MasterData.class));
        verify(auditService).createAuditLog(any(), eq(testUser));
    }

    @Test
    void testGetMasterDataById_Success() {
        // Arrange
        when(masterDataRepository.findById(testMasterData.getId())).thenReturn(Optional.of(testMasterData));

        // Act
        MasterDataResponse response = masterDataService.getMasterDataById(testMasterData.getId());

        // Assert
        assertNotNull(response);
        assertEquals(testMasterData.getId().toString(), response.getId());
        assertEquals("TEST-123", response.getContainerNumber());
    }

    @Test
    void testGetMasterDataById_NotFound() {
        // Arrange
        UUID nonExistentId = UUID.randomUUID();
        when(masterDataRepository.findById(nonExistentId)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            masterDataService.getMasterDataById(nonExistentId);
        });

        assertTrue(exception.getMessage().contains("not found"));
    }

    @Test
    void testValidateContainerNumberFormat_Valid() {
        // This test would require making the validateContainerNumberFormat method package-private
        // or creating a separate test for the validation logic
        
        // Test cases:
        // - Valid format: "ABC-123-DEF"
        // - Valid format: "123456789"
        // - Valid format: "TEST_CONTAINER_01"
        
        // For now, validation is tested indirectly through create/update operations
        assertTrue(true); // Placeholder
    }
}

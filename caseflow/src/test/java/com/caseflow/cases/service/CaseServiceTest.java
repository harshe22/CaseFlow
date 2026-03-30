package com.caseflow.cases.service;

import com.caseflow.cases.dto.*;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.entity.Document;
import com.caseflow.cases.exception.CaseNotFoundException;
import com.caseflow.cases.exception.DocumentNotFoundException;
import com.caseflow.cases.exception.InvalidCaseOperationException;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.cases.repository.DocumentRepository;
import com.caseflow.iam.entity.User;
import com.caseflow.iam.repository.UserRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.service.WorkflowService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CaseServiceTest {

    @Mock private CaseRepository caseRepository;
    @Mock private DocumentRepository documentRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;
    @Mock private WorkflowService workflowService;

    private CaseService caseService;
    private Case testCase;

    @BeforeEach
    void setUp() {
        caseService = new CaseService(caseRepository, documentRepository,
                userRepository, auditLogService, notificationService, workflowService);
        testCase = Case.builder().caseId(1L).title("Test Case")
                .litigantId(1L).lawyerId(2L).filedDate(LocalDateTime.now())
                .status(Case.CaseStatus.FILED).build();
    }

    @Test
    void fileCase_success() {
        CaseRequest request = new CaseRequest();
        request.setTitle("Test"); request.setLitigantId(1L); request.setLawyerId(2L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(new User()));
        when(userRepository.findById(2L)).thenReturn(Optional.of(new User()));
        when(caseRepository.save(any(Case.class))).thenReturn(testCase);

        CaseResponse response = caseService.fileCase(request);
        assertNotNull(response);
        assertEquals("Test Case", response.getTitle());
    }

    @Test
    void getCaseById_notFound_throws() {
        when(caseRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(CaseNotFoundException.class, () -> caseService.getCaseById(99L));
    }

    @Test
    void getCaseById_success() {
        when(caseRepository.findById(1L)).thenReturn(Optional.of(testCase));
        CaseResponse response = caseService.getCaseById(1L);
        assertEquals(1L, response.getCaseId());
    }

    @Test
    void uploadDocument_closedCase_throws() {
        testCase.setStatus(Case.CaseStatus.CLOSED);
        DocumentRequest request = new DocumentRequest();
        request.setCaseId(1L); request.setTitle("Doc"); request.setUri("/path");
        request.setType(Document.DocumentType.EVIDENCE); request.setUploadedBy(1L);

        when(caseRepository.findById(1L)).thenReturn(Optional.of(testCase));

        assertThrows(InvalidCaseOperationException.class, () -> caseService.uploadDocument(request));
    }

    @Test
    void uploadDocument_success() {
        DocumentRequest request = new DocumentRequest();
        request.setCaseId(1L); request.setTitle("Doc"); request.setUri("/path");
        request.setType(Document.DocumentType.EVIDENCE); request.setUploadedBy(1L);

        Document doc = Document.builder().documentId(1L).caseId(1L).title("Doc")
                .type(Document.DocumentType.EVIDENCE).uri("/path")
                .uploadedDate(LocalDateTime.now())
                .verificationStatus(Document.VerificationStatus.PENDING)
                .uploadedBy(1L).build();

        when(caseRepository.findById(1L)).thenReturn(Optional.of(testCase));
        when(documentRepository.save(any(Document.class))).thenReturn(doc);

        DocumentResponse response = caseService.uploadDocument(request);
        assertNotNull(response);
        assertEquals("Doc", response.getTitle());
    }

    @Test
    void getDocumentById_notFound_throws() {
        when(documentRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(DocumentNotFoundException.class, () -> caseService.getDocumentById(99L));
    }

    @Test
    void getAllCases_returnsList() {
        when(caseRepository.findAll()).thenReturn(List.of(testCase));
        List<CaseResponse> result = caseService.getAllCases();
        assertEquals(1, result.size());
    }

    @Test
    void verifyDocument_rejectWithoutReason_throws() {
        Document doc = Document.builder().documentId(1L).caseId(1L)
                .verificationStatus(Document.VerificationStatus.PENDING).build();
        VerificationRequest request = new VerificationRequest();
        request.setStatus(Document.VerificationStatus.REJECTED);
        request.setClerkId(1L);

        when(documentRepository.findById(1L)).thenReturn(Optional.of(doc));

        assertThrows(InvalidCaseOperationException.class, () -> caseService.verifyDocument(1L, request));
    }
}

package com.caseflow.cases.service;

import com.caseflow.cases.dto.*;
import com.caseflow.cases.entity.Case;
import com.caseflow.cases.entity.Document;
import com.caseflow.cases.exception.CaseNotFoundException;
import com.caseflow.cases.exception.DocumentNotFoundException;
import com.caseflow.cases.exception.InvalidCaseOperationException;
import com.caseflow.cases.repository.CaseRepository;
import com.caseflow.cases.repository.DocumentRepository;
import com.caseflow.iam.exception.UserNotFoundException;
import com.caseflow.iam.repository.UserRepository;
import com.caseflow.iam.service.AuditLogService;
import com.caseflow.notifications.dto.NotificationRequest;
import com.caseflow.notifications.enums.NotificationCategory;
import com.caseflow.notifications.service.NotificationService;
import com.caseflow.workflow.service.WorkflowService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class CaseService {

    private final CaseRepository caseRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final WorkflowService workflowService;

    @Autowired
    public CaseService(
            CaseRepository caseRepository,
            DocumentRepository documentRepository,
            UserRepository userRepository,
            AuditLogService auditLogService,
            NotificationService notificationService,
            @Lazy WorkflowService workflowService) {
        this.caseRepository = caseRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.workflowService = workflowService;
    }

    public CaseResponse fileCase(CaseRequest request) {
        userRepository.findById(request.getLitigantId())
                .orElseThrow(() -> new UserNotFoundException("Litigant not found: " + request.getLitigantId()));

        if (request.getLawyerId() != null) {
            userRepository.findById(request.getLawyerId())
                    .orElseThrow(() -> new UserNotFoundException("Lawyer not found: " + request.getLawyerId()));
        }

        Case newCase = Case.builder()
                .title(request.getTitle())
                .litigantId(request.getLitigantId())
                .lawyerId(request.getLawyerId())
                .filedDate(LocalDateTime.now())
                .status(Case.CaseStatus.FILED)
                .build();

        Case saved = caseRepository.save(newCase);

        auditLogService.log(request.getLitigantId(), "CASE_FILED", "Case:" + saved.getCaseId());

        notify(request.getLitigantId(), saved.getCaseId(),
                "Your case '" + saved.getTitle() + "' (Case #" + saved.getCaseId() + ") has been filed.",
                NotificationCategory.CASE);

        if (request.getLawyerId() != null) {
            notify(request.getLawyerId(), saved.getCaseId(),
                    "Case #" + saved.getCaseId() + " has been filed. You are the assigned lawyer.",
                    NotificationCategory.CASE);
        }

        return mapToCaseResponse(saved);
    }

    public DocumentResponse uploadDocument(DocumentRequest request) {
        Case existingCase = caseRepository.findById(request.getCaseId())
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + request.getCaseId()));

        if (existingCase.getStatus() == Case.CaseStatus.CLOSED) {
            throw new InvalidCaseOperationException("Cannot upload documents to a CLOSED case");
        }

        Document document = Document.builder()
                .caseId(request.getCaseId())
                .title(request.getTitle())
                .type(request.getType())
                .uri(request.getUri())
                .uploadedDate(LocalDateTime.now())
                .verificationStatus(Document.VerificationStatus.PENDING)
                .uploadedBy(request.getUploadedBy())
                .build();

        Document saved = documentRepository.save(document);

        auditLogService.log(request.getUploadedBy(), "DOCUMENT_UPLOADED",
                "Document:" + saved.getDocumentId() + " Case:" + request.getCaseId());

        notify(request.getUploadedBy(), request.getCaseId(),
                "Document '" + saved.getTitle() + "' uploaded for Case #" + request.getCaseId() + ". Pending verification.",
                NotificationCategory.CASE);

        return mapToDocumentResponse(saved);
    }

    public DocumentResponse verifyDocument(Long documentId, VerificationRequest request) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found: " + documentId));

        if (request.getStatus() == Document.VerificationStatus.REJECTED
                && (request.getRejectionReason() == null || request.getRejectionReason().isBlank())) {
            throw new InvalidCaseOperationException("Rejection reason is required when rejecting a document");
        }

        document.setVerificationStatus(request.getStatus());
        if (request.getStatus() == Document.VerificationStatus.REJECTED) {
            document.setRejectionReason(request.getRejectionReason());
        } else {
            document.setRejectionReason(null);
        }

        Document saved = documentRepository.save(document);

        String action = request.getStatus() == Document.VerificationStatus.VERIFIED
                ? "DOCUMENT_VERIFIED" : "DOCUMENT_REJECTED";

        auditLogService.log(request.getClerkId(), action,
                "Document:" + documentId + " Case:" + document.getCaseId());

        Case relatedCase = caseRepository.findById(document.getCaseId()).orElse(null);
        if (relatedCase != null) {
            String msg = request.getStatus() == Document.VerificationStatus.VERIFIED
                    ? "Document '" + saved.getTitle() + "' for Case #" + document.getCaseId() + " has been VERIFIED."
                    : "Document '" + saved.getTitle() + "' for Case #" + document.getCaseId()
                      + " has been REJECTED. Reason: " + request.getRejectionReason();

            notify(relatedCase.getLitigantId(), document.getCaseId(), msg, NotificationCategory.CASE);
            if (relatedCase.getLawyerId() != null) {
                notify(relatedCase.getLawyerId(), document.getCaseId(), msg, NotificationCategory.CASE);
            }
        }

        checkAndActivateCase(document.getCaseId());

        return mapToDocumentResponse(saved);
    }

    private void checkAndActivateCase(Long caseId) {
        long totalDocs    = documentRepository.countByCaseId(caseId);
        long verifiedDocs = documentRepository.countByCaseIdAndVerificationStatus(
                caseId, Document.VerificationStatus.VERIFIED);

        if (totalDocs > 0 && totalDocs == verifiedDocs) {
            Case existingCase = caseRepository.findById(caseId)
                    .orElseThrow(() -> new CaseNotFoundException("Case not found"));

            if (existingCase.getStatus() == Case.CaseStatus.FILED) {
                existingCase.setStatus(Case.CaseStatus.ACTIVE);
                caseRepository.save(existingCase);

                auditLogService.log(existingCase.getLitigantId(), "CASE_ACTIVATED",
                        "Case:" + caseId + " AllDocumentsVerified");

                String msg = "Case #" + caseId + " is now ACTIVE. All documents have been verified.";
                notify(existingCase.getLitigantId(), caseId, msg, NotificationCategory.CASE);
                if (existingCase.getLawyerId() != null) {
                    notify(existingCase.getLawyerId(), caseId, msg, NotificationCategory.CASE);
                }

                workflowService.advanceWorkflow(caseId);
            }
        }
    }

    public CaseResponse updateCaseStatus(Long caseId, Case.CaseStatus newStatus, Long updatedBy) {
        Case existingCase = caseRepository.findById(caseId)
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + caseId));

        Case.CaseStatus oldStatus = existingCase.getStatus();
        existingCase.setStatus(newStatus);
        Case saved = caseRepository.save(existingCase);

        auditLogService.log(updatedBy, "CASE_STATUS_UPDATED",
                "Case:" + caseId + " From:" + oldStatus + " To:" + newStatus);

        if (newStatus == Case.CaseStatus.CLOSED) {
            String msg = "Case #" + caseId + " has been CLOSED.";
            notify(saved.getLitigantId(), caseId, msg, NotificationCategory.CASE);
            if (saved.getLawyerId() != null) {
                notify(saved.getLawyerId(), caseId, msg, NotificationCategory.CASE);
            }
        }

        return mapToCaseResponse(saved);
    }

    public CaseResponse getCaseById(Long caseId) {
        return mapToCaseResponse(caseRepository.findById(caseId)
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + caseId)));
    }

    public List<CaseResponse> getAllCases() {
        return caseRepository.findAll().stream().map(this::mapToCaseResponse).toList();
    }

    public List<CaseResponse> getCasesByLitigant(Long litigantId) {
        return caseRepository.findByLitigantId(litigantId).stream().map(this::mapToCaseResponse).toList();
    }

    public List<CaseResponse> getCasesByLawyer(Long lawyerId) {
        return caseRepository.findByLawyerId(lawyerId).stream().map(this::mapToCaseResponse).toList();
    }

    public List<CaseResponse> getCasesByStatus(Case.CaseStatus status) {
        return caseRepository.findByStatus(status).stream().map(this::mapToCaseResponse).toList();
    }

    public List<DocumentResponse> getDocumentsByCaseId(Long caseId) {
        caseRepository.findById(caseId)
                .orElseThrow(() -> new CaseNotFoundException("Case not found: " + caseId));
        return documentRepository.findByCaseId(caseId).stream().map(this::mapToDocumentResponse).toList();
    }

    public List<DocumentResponse> getPendingDocuments() {
        return documentRepository.findByVerificationStatus(Document.VerificationStatus.PENDING)
                .stream().map(this::mapToDocumentResponse).toList();
    }

    public DocumentResponse getDocumentById(Long documentId) {
        return mapToDocumentResponse(documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException("Document not found: " + documentId)));
    }

    private void notify(Long userId, Long caseId, String message, NotificationCategory category) {
        try {
            NotificationRequest req = new NotificationRequest();
            req.setUserId(userId);
            req.setCaseId(caseId);
            req.setMessage(message);
            req.setCategory(category);
            notificationService.createNotification(req);
        } catch (Exception e) {
            log.warn("Notification failed silently: {}", e.getMessage());
        }
    }

    private CaseResponse mapToCaseResponse(Case c) {
        CaseResponse res = new CaseResponse();
        res.setCaseId(c.getCaseId());
        res.setTitle(c.getTitle());
        res.setLitigantId(c.getLitigantId());
        res.setLawyerId(c.getLawyerId());
        res.setFiledDate(c.getFiledDate());
        res.setStatus(c.getStatus());
        return res;
    }

    private DocumentResponse mapToDocumentResponse(Document d) {
        DocumentResponse res = new DocumentResponse();
        res.setDocumentId(d.getDocumentId());
        res.setCaseId(d.getCaseId());
        res.setTitle(d.getTitle());
        res.setType(d.getType());
        res.setUri(d.getUri());
        res.setUploadedDate(d.getUploadedDate());
        res.setVerificationStatus(d.getVerificationStatus());
        res.setUploadedBy(d.getUploadedBy());
        res.setRejectionReason(d.getRejectionReason());
        return res;
    }
}

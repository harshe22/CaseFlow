package com.caseflow.cases.dto;

import com.caseflow.cases.entity.Document;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DocumentRequest {

    @NotNull(message = "Case ID is required")
    private Long caseId;

    @NotBlank(message = "Title is required")
    @Size(min = 2, max = 255, message = "Title must be between 2 and 255 characters")
    private String title;

    @NotNull(message = "Document type is required")
    private Document.DocumentType type;

    @NotBlank(message = "URI is required")
    private String uri;

    @NotNull(message = "Uploaded By is required")
    private Long uploadedBy;
}

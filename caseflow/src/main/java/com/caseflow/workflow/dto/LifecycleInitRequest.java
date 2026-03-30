package com.caseflow.workflow.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import java.util.List;

@Data
public class LifecycleInitRequest {

    @NotBlank(message = "Case type is required")
    private String caseType = "civil";

    @NotBlank(message = "Mode is required")
    private String mode = "auto";

    private List<ManualStageRequest> stages;
}

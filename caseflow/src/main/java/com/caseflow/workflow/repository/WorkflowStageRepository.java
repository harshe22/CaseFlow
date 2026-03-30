package com.caseflow.workflow.repository;

import com.caseflow.workflow.entity.WorkflowStage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowStageRepository extends JpaRepository<WorkflowStage, Long> {

    List<WorkflowStage> findByCaseIdOrderBySequenceNumber(Long caseId);

    Optional<WorkflowStage> findByCaseIdAndActiveTrue(Long caseId);

    Optional<WorkflowStage> findByCaseIdAndSequenceNumber(Long caseId, Integer sequenceNumber);

    List<WorkflowStage> findByCaseIdAndRoleResponsible(
            Long caseId, WorkflowStage.RoleResponsible role);

    long countByCaseId(Long caseId);
}

package com.caseflow.compliance.repository;

import com.caseflow.compliance.entity.Audit;
import com.caseflow.compliance.entity.Audit.AuditStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditRepository extends JpaRepository<Audit, Long> {
    List<Audit> findByAdminId(Long adminId);
    List<Audit> findByStatus(AuditStatus status);
}

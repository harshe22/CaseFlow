package com.caseflow.appeals.repository;

import com.caseflow.appeals.entity.Appeal;
import com.caseflow.appeals.entity.Appeal.AppealStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AppealRepository extends JpaRepository<Appeal, Long> {
    List<Appeal> findByCaseId(Long caseId);
    List<Appeal> findByFiledByUserId(Long userId);
    List<Appeal> findByStatus(AppealStatus status);
    long countByCaseId(Long caseId);

    boolean existsByCaseIdAndStatus(Long caseId, AppealStatus status);
}

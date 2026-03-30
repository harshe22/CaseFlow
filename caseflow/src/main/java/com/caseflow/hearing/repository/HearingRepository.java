package com.caseflow.hearing.repository;

import com.caseflow.hearing.entity.Hearing;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HearingRepository extends JpaRepository<Hearing, Long> {

    List<Hearing> findByCaseId(Long caseId);

    List<Hearing> findByJudgeId(Long judgeId);

    List<Hearing> findByStatus(Hearing.HearingStatus status);

    List<Hearing> findByJudgeIdAndStatus(Long judgeId, Hearing.HearingStatus status);

    List<Hearing> findByCaseIdAndStatus(Long caseId, Hearing.HearingStatus status);
}

package com.caseflow.reporting.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReportMetrics {

    private long totalCasesFiled;
    private long casesActive;
    private long casesClosed;
    private long casesAdjourned;
    private long totalDocuments;
    private double documentVerificationRate;   // verified / total
    private double documentRejectionRate;      // rejected / total
    private double caseClearanceRate;          // closed / (closed + active)

    private long totalHearingsScheduled;
    private long hearingsCompleted;
    private long hearingsRescheduled;
    private double hearingCompletionRate;      // completed / scheduled

    private long totalSlaRecords;
    private long slaBreaches;
    private double slaAdherenceRate;           // ontime / total

    private long totalAppeals;
    private long appealsUpheld;
    private long appealsDismissed;
    private double appealRate;                 // appeals / total closed cases

    private long totalComplianceChecks;
    private long compliancePasses;
    private long complianceFailures;
    private double compliancePassRate;         // passes / total
}

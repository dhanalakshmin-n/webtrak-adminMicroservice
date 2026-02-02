package com.webtrak.admin.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cron job placeholders:
 * - Monthly leave addition
 * - Auto leave manager approval (after 2 minutes)
 * - Allocation cleanup
 */
@Component
@RequiredArgsConstructor
public class CronJobs {

    /**
     * TODO: run monthly; add leave balance for all employees (e.g. +1.5 or 2 days per month).
     */
    @Scheduled(cron = "${cron.monthly-leave:0 0 0 1 * *}") // default: 1st of month midnight
    public void monthlyLeaveAddition() {
        // TODO: implement monthly leave addition
    }

    /**
     * TODO: run every minute or every 2 min; auto-approve leave requests pending manager approval for > 2 min.
     */
    @Scheduled(cron = "${cron.auto-leave-approval:0 */2 * * * *}") // default: every 2 min
    public void autoLeaveManagerApproval() {
        // TODO: call employee-service or local logic to auto-approve pending manager approvals
    }

    /**
     * TODO: run daily; cleanup expired allocations (end_date in past), update bench if needed.
     */
    @Scheduled(cron = "${cron.allocation-cleanup:0 0 1 * * *}") // default: 1 AM daily
    public void allocationCleanup() {
        // TODO: implement allocation cleanup; preserve history (soft delete or archive)
    }
}

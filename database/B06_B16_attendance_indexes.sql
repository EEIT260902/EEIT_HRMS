/*
 * B-06 ~ B-16 query-support indexes for SQL Server 2019+.
 * Safe to re-run. No employee-module objects are modified.
 */
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_leave_requests_employee_status_start' AND object_id = OBJECT_ID(N'dbo.leave_requests'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_leave_requests_employee_status_start
        ON dbo.leave_requests (employee_id, status, start_at)
        INCLUDE (end_at, requested_minutes, leave_type_id);
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_overtime_requests_employee_status_start' AND object_id = OBJECT_ID(N'dbo.overtime_requests'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_overtime_requests_employee_status_start
        ON dbo.overtime_requests (employee_id, status, start_at)
        INCLUDE (end_at, requested_minutes, approved_minutes, overtime_type);
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_attendance_summaries_period_current' AND object_id = OBJECT_ID(N'dbo.attendance_summaries'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_attendance_summaries_period_current
        ON dbo.attendance_summaries (period_start, is_current, employee_id)
        INCLUDE (summary_id, revision_no, status);
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_leave_approvals_request_decided' AND object_id = OBJECT_ID(N'dbo.leave_approvals'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_leave_approvals_request_decided
        ON dbo.leave_approvals (leave_request_id, decided_at);
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = N'IX_leave_approvals_approver' AND object_id = OBJECT_ID(N'dbo.leave_approvals'))
BEGIN
    CREATE NONCLUSTERED INDEX IX_leave_approvals_approver
        ON dbo.leave_approvals (approver_id);
END;
GO

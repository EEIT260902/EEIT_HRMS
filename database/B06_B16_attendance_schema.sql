/*
 * B-06 ~ B-16 incremental attendance schema for SQL Server 2019+.
 * Creates only second-phase attendance tables that may not exist yet.
 * Existing B-01 ~ B-05 core tables (employees, shifts, assignments,
 * attendance_records, leave_types, leave_balances, leave_requests,
 * attendance_punches) are not altered here.
 */

IF OBJECT_ID(N'dbo.work_calendars', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.work_calendars (
        work_date DATE NOT NULL CONSTRAINT PK_work_calendars PRIMARY KEY,
        is_workday BIT NOT NULL,
        description NVARCHAR(200) NULL
    );
END;
GO

IF OBJECT_ID(N'dbo.leave_approvals', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.leave_approvals (
        approval_id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_leave_approvals PRIMARY KEY,
        leave_request_id BIGINT NOT NULL,
        approver_id BIGINT NOT NULL,
        decision VARCHAR(20) NOT NULL,
        decision_note NVARCHAR(500) NULL,
        decided_at DATETIME2(3) NOT NULL CONSTRAINT DF_leave_approvals_decided_at DEFAULT (SYSUTCDATETIME()),
        CONSTRAINT FK_leave_approvals_leave_request_id FOREIGN KEY (leave_request_id) REFERENCES dbo.leave_requests(leave_request_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_leave_approvals_approver_id FOREIGN KEY (approver_id) REFERENCES dbo.employees(employee_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_leave_approvals_decision CHECK (decision IN ('APPROVED','REJECTED','CORRECTED','CANCELLED'))
    );
    CREATE NONCLUSTERED INDEX IX_leave_approvals_request_decided ON dbo.leave_approvals(leave_request_id, decided_at);
    CREATE NONCLUSTERED INDEX IX_leave_approvals_approver ON dbo.leave_approvals(approver_id);
END;
GO

IF OBJECT_ID(N'dbo.overtime_requests', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.overtime_requests (
        overtime_request_id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_overtime_requests PRIMARY KEY,
        employee_id BIGINT NOT NULL,
        start_at DATETIME2(3) NOT NULL,
        end_at DATETIME2(3) NOT NULL,
        requested_minutes INT NOT NULL,
        approved_minutes INT NULL,
        overtime_type VARCHAR(30) NOT NULL,
        reason NVARCHAR(500) NOT NULL,
        status VARCHAR(20) NOT NULL CONSTRAINT DF_overtime_requests_status DEFAULT ('DRAFT'),
        decided_by BIGINT NULL,
        decided_at DATETIME2(3) NULL,
        decision_note NVARCHAR(500) NULL,
        created_at DATETIME2(3) NOT NULL CONSTRAINT DF_overtime_requests_created_at DEFAULT (SYSUTCDATETIME()),
        updated_at DATETIME2(3) NOT NULL CONSTRAINT DF_overtime_requests_updated_at DEFAULT (SYSUTCDATETIME()),
        version BIGINT NOT NULL CONSTRAINT DF_overtime_requests_version DEFAULT (0),
        CONSTRAINT FK_overtime_requests_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(employee_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_overtime_requests_decided_by FOREIGN KEY (decided_by) REFERENCES dbo.employees(employee_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_overtime_requests_range CHECK (end_at > start_at),
        CONSTRAINT CK_overtime_requests_minutes CHECK (requested_minutes > 0 AND (approved_minutes IS NULL OR approved_minutes >= 0)),
        CONSTRAINT CK_overtime_requests_status CHECK (status IN ('DRAFT','PENDING','APPROVED','REJECTED','CANCELLED')),
        CONSTRAINT CK_overtime_requests_approved CHECK (status <> 'APPROVED' OR (approved_minutes IS NOT NULL AND decided_by IS NOT NULL AND decided_at IS NOT NULL)),
        CONSTRAINT CK_overtime_requests_not_self_approved CHECK (decided_by IS NULL OR decided_by <> employee_id),
        CONSTRAINT CK_overtime_requests_type CHECK (overtime_type IN ('WEEKDAY','REST_DAY','HOLIDAY'))
    );
    CREATE NONCLUSTERED INDEX IX_overtime_requests_employee_status_start ON dbo.overtime_requests(employee_id, status, start_at) INCLUDE (end_at, requested_minutes, approved_minutes, overtime_type);
    CREATE NONCLUSTERED INDEX IX_overtime_requests_decider ON dbo.overtime_requests(decided_by);
END;
GO

IF OBJECT_ID(N'dbo.attendance_summaries', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.attendance_summaries (
        summary_id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_attendance_summaries PRIMARY KEY,
        employee_id BIGINT NOT NULL,
        period_start DATE NOT NULL,
        revision_no INT NOT NULL,
        status VARCHAR(20) NOT NULL CONSTRAINT DF_attendance_summaries_status DEFAULT ('DRAFT'),
        is_current BIT NOT NULL CONSTRAINT DF_attendance_summaries_is_current DEFAULT (0),
        finalized_at DATETIME2(3) NULL,
        finalized_by BIGINT NULL,
        CONSTRAINT UQ_attendance_summaries_employee_period_revision UNIQUE (employee_id, period_start, revision_no),
        CONSTRAINT FK_attendance_summaries_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(employee_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT FK_attendance_summaries_finalized_by FOREIGN KEY (finalized_by) REFERENCES dbo.user_accounts(user_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_attendance_summaries_period_revision CHECK (DAY(period_start)=1 AND revision_no>0),
        CONSTRAINT CK_attendance_summaries_status CHECK (status IN ('DRAFT','FINALIZED','VOID')),
        CONSTRAINT CK_attendance_summaries_finalized CHECK (status <> 'FINALIZED' OR (finalized_at IS NOT NULL AND finalized_by IS NOT NULL)),
        CONSTRAINT CK_attendance_summaries_current CHECK (is_current=0 OR status='FINALIZED')
    );
    CREATE UNIQUE NONCLUSTERED INDEX UX_attendance_summaries_current ON dbo.attendance_summaries(employee_id, period_start) WHERE is_current=1;
    CREATE NONCLUSTERED INDEX IX_attendance_summaries_period_current ON dbo.attendance_summaries(period_start, is_current, employee_id) INCLUDE (summary_id, revision_no, status);
END;
GO

IF OBJECT_ID(N'dbo.attendance_summary_items', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.attendance_summary_items (
        summary_item_id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_attendance_summary_items PRIMARY KEY,
        summary_id BIGINT NOT NULL,
        item_code VARCHAR(50) NOT NULL,
        minutes INT NOT NULL,
        paid_ratio_snapshot DECIMAL(9,6) NULL,
        CONSTRAINT UQ_attendance_summary_items_summary_code UNIQUE (summary_id, item_code),
        CONSTRAINT FK_attendance_summary_items_summary FOREIGN KEY (summary_id) REFERENCES dbo.attendance_summaries(summary_id) ON DELETE NO ACTION ON UPDATE NO ACTION,
        CONSTRAINT CK_attendance_summary_items_minutes CHECK (minutes >= 0),
        CONSTRAINT CK_attendance_summary_items_paid_ratio CHECK (paid_ratio_snapshot IS NULL OR paid_ratio_snapshot BETWEEN 0 AND 1)
    );
END;
GO

/* ============================================================================
 * EEIT HRMS 企業人力資源管理系統 — 基礎資料表與模組 A 種子初始化腳本
 * 支援冪等重複執行（Idempotent）
 * ============================================================================ */

IF DB_ID(N'HRMSDB') IS NULL
BEGIN
    CREATE DATABASE HRMSDB;
END;
GO

USE HRMSDB;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

/* ============================================================================
 * 1. 組織與員工主檔資料表
 * ============================================================================ */
IF OBJECT_ID('dbo.departments', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.departments (
        department_id   BIGINT IDENTITY(1,1) NOT NULL,
        department_code VARCHAR(30)          NOT NULL,
        department_name NVARCHAR(100)        NOT NULL,
        location        NVARCHAR(100)        NULL,
        is_active       BIT                  NOT NULL CONSTRAINT DF_departments_active DEFAULT (1),
        created_at      DATETIME2            NOT NULL CONSTRAINT DF_departments_created DEFAULT (SYSDATETIME()),
        updated_at      DATETIME2            NOT NULL CONSTRAINT DF_departments_updated DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_departments PRIMARY KEY (department_id),
        CONSTRAINT UQ_departments_code UNIQUE (department_code)
    );
END;
GO

IF OBJECT_ID('dbo.positions', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.positions (
        position_id   BIGINT IDENTITY(1,1) NOT NULL,
        position_code VARCHAR(30)          NOT NULL,
        position_name NVARCHAR(100)        NOT NULL,
        description   NVARCHAR(500)        NULL,
        is_active     BIT                  NOT NULL CONSTRAINT DF_positions_active DEFAULT (1),
        created_at    DATETIME2            NOT NULL CONSTRAINT DF_positions_created DEFAULT (SYSDATETIME()),
        updated_at    DATETIME2            NOT NULL CONSTRAINT DF_positions_updated DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_positions PRIMARY KEY (position_id),
        CONSTRAINT UQ_positions_code UNIQUE (position_code)
    );
END;
GO

IF OBJECT_ID('dbo.employees', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.employees (
        employee_id                BIGINT IDENTITY(1,1) NOT NULL,
        employee_no                VARCHAR(30)          NOT NULL,
        full_name                  NVARCHAR(100)        NOT NULL,
        gender                     VARCHAR(10)          NULL,
        email                      NVARCHAR(254)        NOT NULL,
        phone                      VARCHAR(30)          NULL,
        department_id              BIGINT               NOT NULL,
        position_id                BIGINT               NOT NULL,
        manager_id                 BIGINT               NULL,
        hire_date                  DATE                 NOT NULL,
        termination_date           DATE                 NULL,
        card_uid                   VARCHAR(50)          NULL,
        employment_status          VARCHAR(20)          NOT NULL CONSTRAINT DF_employees_status DEFAULT ('ACTIVE'),
        emergency_contact_name     NVARCHAR(100)        NULL,
        emergency_contact_relation NVARCHAR(30)         NULL,
        emergency_contact_phone    VARCHAR(30)          NULL,
        created_at                 DATETIME2            NOT NULL CONSTRAINT DF_employees_created DEFAULT (SYSDATETIME()),
        updated_at                 DATETIME2            NOT NULL CONSTRAINT DF_employees_updated DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_employees PRIMARY KEY (employee_id),
        CONSTRAINT UQ_employees_no UNIQUE (employee_no),
        CONSTRAINT UQ_employees_email UNIQUE (email),
        CONSTRAINT FK_employees_dept FOREIGN KEY (department_id) REFERENCES dbo.departments (department_id),
        CONSTRAINT FK_employees_pos FOREIGN KEY (position_id) REFERENCES dbo.positions (position_id),
        CONSTRAINT FK_employees_manager FOREIGN KEY (manager_id) REFERENCES dbo.employees (employee_id),
        CONSTRAINT CK_employees_self_mgr CHECK (manager_id IS NULL OR manager_id <> employee_id),
        CONSTRAINT CK_employees_term_dt CHECK (termination_date IS NULL OR termination_date >= hire_date),
        CONSTRAINT CK_employees_term_req CHECK (employment_status NOT IN ('TERMINATED', 'RETIRED') OR termination_date IS NOT NULL),
        CONSTRAINT CK_employees_gender CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE')),
        CONSTRAINT CK_employees_no_numeric CHECK (LEN(employee_no) > 0 AND employee_no COLLATE Latin1_General_BIN2 NOT LIKE '%[^0-9]%'),
        CONSTRAINT CK_employees_status CHECK (employment_status IN (
            'ACTIVE', 'PROBATION', 'PENDING_ONBOARD', 'CONTRACT', 'PART_TIME',
            'INTERN', 'ON_LEAVE', 'SUSPENDED', 'RESIGNING', 'TERMINATED', 'RETIRED'
        ))
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UQ_employees_card_uid' AND object_id = OBJECT_ID('dbo.employees'))
BEGIN
    CREATE UNIQUE NONCLUSTERED INDEX UQ_employees_card_uid
        ON dbo.employees (card_uid)
        WHERE card_uid IS NOT NULL;
END;
GO

/* ============================================================================
 * 2. 帳號、角色、權限與雙人覆核／稽核資料表
 * ============================================================================ */
IF OBJECT_ID('dbo.user_accounts', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.user_accounts (
        user_id               BIGINT IDENTITY(1,1) NOT NULL,
        employee_id           BIGINT               NULL,
        username              VARCHAR(50)          NOT NULL,
        password_hash         VARCHAR(255)         NOT NULL,
        is_active             BIT                  NOT NULL CONSTRAINT DF_user_accounts_active DEFAULT (1),
        account_locked        BIT                  NOT NULL CONSTRAINT DF_user_accounts_locked DEFAULT (0),
        failed_login_attempts INT                  NOT NULL CONSTRAINT DF_user_accounts_failed DEFAULT (0),
        locked_until          DATETIME2            NULL,
        security_version      INT                  NOT NULL CONSTRAINT DF_user_accounts_secver DEFAULT (1),
        must_change_password  BIT                  NOT NULL CONSTRAINT DF_user_accounts_must_chg_pwd DEFAULT (0),
        last_login_at         DATETIME2            NULL,
        created_at            DATETIME2            NOT NULL CONSTRAINT DF_user_accounts_created DEFAULT (SYSDATETIME()),
        updated_at            DATETIME2            NOT NULL CONSTRAINT DF_user_accounts_updated DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_user_accounts PRIMARY KEY (user_id),
        CONSTRAINT UQ_user_accounts_username UNIQUE (username),
        CONSTRAINT FK_user_accounts_emp FOREIGN KEY (employee_id) REFERENCES dbo.employees (employee_id)
    );
END;
GO

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'UQ_user_accounts_employee_id' AND object_id = OBJECT_ID('dbo.user_accounts'))
BEGIN
    CREATE UNIQUE NONCLUSTERED INDEX UQ_user_accounts_employee_id
        ON dbo.user_accounts (employee_id)
        WHERE employee_id IS NOT NULL;
END;
GO

IF OBJECT_ID('dbo.roles', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.roles (
        role_id      BIGINT IDENTITY(1,1) NOT NULL,
        role_code    VARCHAR(40)          NOT NULL,
        role_name    NVARCHAR(100)        NOT NULL,
        is_protected BIT                  NOT NULL CONSTRAINT DF_roles_protected DEFAULT (0),
        is_active    BIT                  NOT NULL CONSTRAINT DF_roles_active DEFAULT (1),
        created_at   DATETIME2            NOT NULL CONSTRAINT DF_roles_created DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_roles PRIMARY KEY (role_id),
        CONSTRAINT UQ_roles_code UNIQUE (role_code)
    );
END;
GO

IF OBJECT_ID('dbo.permissions', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.permissions (
        permission_id   BIGINT IDENTITY(1,1) NOT NULL,
        permission_code VARCHAR(60)          NOT NULL,
        permission_name NVARCHAR(100)        NOT NULL,
        module_code     VARCHAR(20)          NOT NULL,
        is_sensitive    BIT                  NOT NULL CONSTRAINT DF_permissions_sensitive DEFAULT (0),
        is_active       BIT                  NOT NULL CONSTRAINT DF_permissions_active DEFAULT (1),
        CONSTRAINT PK_permissions PRIMARY KEY (permission_id),
        CONSTRAINT UQ_permissions_code UNIQUE (permission_code)
    );
END;
GO

IF OBJECT_ID('dbo.user_roles', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.user_roles (
        user_id     BIGINT    NOT NULL,
        role_id     BIGINT    NOT NULL,
        assigned_by BIGINT    NULL,
        assigned_at DATETIME2 NOT NULL CONSTRAINT DF_user_roles_assigned DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_user_roles PRIMARY KEY (user_id, role_id),
        CONSTRAINT FK_user_roles_user FOREIGN KEY (user_id) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT FK_user_roles_role FOREIGN KEY (role_id) REFERENCES dbo.roles (role_id),
        CONSTRAINT FK_user_roles_assigned FOREIGN KEY (assigned_by) REFERENCES dbo.user_accounts (user_id)
    );
END;
GO

IF OBJECT_ID('dbo.role_permissions', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.role_permissions (
        role_id       BIGINT      NOT NULL,
        permission_id BIGINT      NOT NULL,
        data_scope    VARCHAR(20) NOT NULL,
        granted_by    BIGINT      NULL,
        granted_at    DATETIME2   NOT NULL CONSTRAINT DF_role_permissions_granted DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_role_permissions PRIMARY KEY (role_id, permission_id, data_scope),
        CONSTRAINT FK_role_permissions_role FOREIGN KEY (role_id) REFERENCES dbo.roles (role_id),
        CONSTRAINT FK_role_permissions_perm FOREIGN KEY (permission_id) REFERENCES dbo.permissions (permission_id),
        CONSTRAINT FK_role_permissions_granter FOREIGN KEY (granted_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_role_permissions_scope CHECK (data_scope IN ('SELF', 'DIRECT_REPORTS', 'ASSIGNED', 'ALL'))
    );
END;
GO

IF OBJECT_ID('dbo.user_permission_grants', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.user_permission_grants (
        grant_id      BIGINT IDENTITY(1,1) NOT NULL,
        user_id       BIGINT               NOT NULL,
        permission_id BIGINT               NOT NULL,
        data_scope    VARCHAR(20)          NOT NULL,
        valid_from    DATETIME2            NOT NULL,
        valid_until   DATETIME2            NOT NULL,
        granted_by    BIGINT               NOT NULL,
        reason        NVARCHAR(300)        NOT NULL,
        revoked_by    BIGINT               NULL,
        revoked_at    DATETIME2            NULL,
        created_at    DATETIME2            NOT NULL CONSTRAINT DF_upg_created DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_user_permission_grants PRIMARY KEY (grant_id),
        CONSTRAINT FK_upg_user FOREIGN KEY (user_id) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT FK_upg_perm FOREIGN KEY (permission_id) REFERENCES dbo.permissions (permission_id),
        CONSTRAINT FK_upg_granter FOREIGN KEY (granted_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT FK_upg_revoker FOREIGN KEY (revoked_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_upg_scope CHECK (data_scope IN ('SELF', 'DIRECT_REPORTS', 'ASSIGNED', 'ALL')),
        CONSTRAINT CK_upg_period CHECK (valid_until > valid_from),
        CONSTRAINT CK_upg_no_self CHECK (granted_by <> user_id)
    );
END;
GO

IF OBJECT_ID('dbo.permission_change_requests', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.permission_change_requests (
        request_id      BIGINT IDENTITY(1,1) NOT NULL,
        requested_by    BIGINT               NOT NULL,
        action_type     VARCHAR(40)          NOT NULL,
        target_user_id  BIGINT               NULL,
        target_role_id  BIGINT               NULL,
        permission_id   BIGINT               NULL,
        target_grant_id BIGINT               NULL,
        data_scope      VARCHAR(20)          NULL,
        request_payload NVARCHAR(MAX)        NOT NULL,
        payload_hash    BINARY(32)           NOT NULL,
        reason          NVARCHAR(500)        NOT NULL,
        status          VARCHAR(20)          NOT NULL CONSTRAINT DF_pcr_status DEFAULT ('PENDING'),
        expires_at      DATETIME2            NOT NULL,
        executed_by     BIGINT               NULL,
        executed_at     DATETIME2            NULL,
        version         BIGINT               NOT NULL CONSTRAINT DF_pcr_ver DEFAULT (0),
        created_at      DATETIME2            NOT NULL CONSTRAINT DF_pcr_created DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_perm_change_requests PRIMARY KEY (request_id),
        CONSTRAINT FK_pcr_requester FOREIGN KEY (requested_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT FK_pcr_tuser FOREIGN KEY (target_user_id) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT FK_pcr_trole FOREIGN KEY (target_role_id) REFERENCES dbo.roles (role_id),
        CONSTRAINT FK_pcr_perm FOREIGN KEY (permission_id) REFERENCES dbo.permissions (permission_id),
        CONSTRAINT FK_pcr_grant FOREIGN KEY (target_grant_id) REFERENCES dbo.user_permission_grants (grant_id),
        CONSTRAINT FK_pcr_executor FOREIGN KEY (executed_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_pcr_scope CHECK (data_scope IS NULL OR data_scope IN ('SELF', 'DIRECT_REPORTS', 'ASSIGNED', 'ALL')),
        CONSTRAINT CK_pcr_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'EXECUTED', 'EXPIRED', 'CANCELLED')),
        CONSTRAINT CK_pcr_json CHECK (ISJSON(request_payload) = 1)
    );
END;
GO

IF OBJECT_ID('dbo.permission_change_approvals', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.permission_change_approvals (
        request_id            BIGINT        NOT NULL,
        approver_user_id      BIGINT        NOT NULL,
        decision              VARCHAR(20)   NOT NULL,
        approved_payload_hash BINARY(32)    NOT NULL,
        comment               NVARCHAR(500) NULL,
        decided_at            DATETIME2     NOT NULL CONSTRAINT DF_pca_decided DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_perm_change_approvals PRIMARY KEY (request_id, approver_user_id),
        CONSTRAINT FK_pca_req FOREIGN KEY (request_id) REFERENCES dbo.permission_change_requests (request_id),
        CONSTRAINT FK_pca_approver FOREIGN KEY (approver_user_id) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_pca_decision CHECK (decision IN ('APPROVED', 'REJECTED'))
    );
END;
GO

IF OBJECT_ID('dbo.employee_job_histories', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.employee_job_histories (
        history_id        BIGINT IDENTITY(1,1) NOT NULL,
        employee_id       BIGINT               NOT NULL,
        change_type       VARCHAR(30)          NOT NULL,
        effective_date    DATE                 NOT NULL,
        old_department_id BIGINT               NULL,
        new_department_id BIGINT               NULL,
        old_position_id   BIGINT               NULL,
        new_position_id   BIGINT               NULL,
        old_manager_id    BIGINT               NULL,
        new_manager_id    BIGINT               NULL,
        reason            NVARCHAR(500)        NULL,
        changed_by        BIGINT               NULL,
        created_at        DATETIME2            NOT NULL CONSTRAINT DF_ejh_created DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_employee_job_histories PRIMARY KEY (history_id),
        CONSTRAINT FK_ejh_emp FOREIGN KEY (employee_id) REFERENCES dbo.employees (employee_id),
        CONSTRAINT FK_ejh_old_dept FOREIGN KEY (old_department_id) REFERENCES dbo.departments (department_id),
        CONSTRAINT FK_ejh_new_dept FOREIGN KEY (new_department_id) REFERENCES dbo.departments (department_id),
        CONSTRAINT FK_ejh_old_pos FOREIGN KEY (old_position_id) REFERENCES dbo.positions (position_id),
        CONSTRAINT FK_ejh_new_pos FOREIGN KEY (new_position_id) REFERENCES dbo.positions (position_id),
        CONSTRAINT FK_ejh_old_mgr FOREIGN KEY (old_manager_id) REFERENCES dbo.employees (employee_id),
        CONSTRAINT FK_ejh_new_mgr FOREIGN KEY (new_manager_id) REFERENCES dbo.employees (employee_id),
        CONSTRAINT FK_ejh_changed FOREIGN KEY (changed_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_ejh_type CHECK (change_type IN ('HIRE', 'TRANSFER', 'PROMOTION', 'MANAGER_CHANGE', 'TERMINATION'))
    );
END;
GO

IF OBJECT_ID('dbo.resignation_requests', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.resignation_requests (
        request_id        BIGINT IDENTITY(1,1) NOT NULL,
        employee_id       BIGINT               NOT NULL,
        resignation_type  VARCHAR(30)          NOT NULL CONSTRAINT DF_resign_type DEFAULT ('VOLUNTARY'),
        expected_last_day DATE                 NOT NULL,
        reason            NVARCHAR(500)        NOT NULL,
        handover_notes    NVARCHAR(1000)       NULL,
        status            VARCHAR(20)          NOT NULL CONSTRAINT DF_resign_status DEFAULT ('PENDING'),
        reviewed_by       BIGINT               NULL,
        reviewed_at       DATETIME2            NULL,
        review_comment    NVARCHAR(500)        NULL,
        created_at        DATETIME2            NOT NULL CONSTRAINT DF_resign_created DEFAULT (SYSDATETIME()),
        updated_at        DATETIME2            NOT NULL CONSTRAINT DF_resign_updated DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_resignation_requests PRIMARY KEY (request_id),
        CONSTRAINT FK_resign_emp FOREIGN KEY (employee_id) REFERENCES dbo.employees (employee_id),
        CONSTRAINT FK_resign_reviewer FOREIGN KEY (reviewed_by) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_resign_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED', 'CANCELLED'))
    );
END;
GO

IF OBJECT_ID('dbo.audit_logs', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.audit_logs (
        audit_id       BIGINT IDENTITY(1,1) NOT NULL,
        actor_user_id  BIGINT               NULL,
        event_code     VARCHAR(60)          NOT NULL,
        module_code    VARCHAR(20)          NOT NULL,
        resource_type  VARCHAR(50)          NULL,
        resource_id    VARCHAR(60)          NULL,
        result         VARCHAR(20)          NOT NULL,
        ip_address     VARCHAR(64)          NULL,
        change_summary NVARCHAR(1000)       NULL,
        created_at     DATETIME2            NOT NULL CONSTRAINT DF_audit_logs_created DEFAULT (SYSDATETIME()),
        CONSTRAINT PK_audit_logs PRIMARY KEY (audit_id),
        CONSTRAINT FK_audit_actor FOREIGN KEY (actor_user_id) REFERENCES dbo.user_accounts (user_id),
        CONSTRAINT CK_audit_result CHECK (result IN ('SUCCESS', 'FAILURE', 'DENIED'))
    );
END;
GO

/* ============================================================================
 * 3. 權限與角色種子資料（冪等同步）
 * ============================================================================ */
MERGE dbo.permissions AS target
USING (VALUES
    ('DEPT_READ',          N'檢視部門主檔',             'EMP', 0),
    ('DEPT_MANAGE',        N'新增修改與停用部門',       'EMP', 0),
    ('POSITION_READ',      N'檢視職位主檔',             'EMP', 0),
    ('POSITION_MANAGE',    N'新增修改與停用職位',       'EMP', 0),
    ('EMPLOYEE_READ',      N'檢視員工名冊與歷程',       'EMP', 0),
    ('EMPLOYEE_MANAGE',    N'員工建檔與職務調動',       'EMP', 1),
    ('HR_ANALYTICS_READ',  N'檢視全公司人力統計圖表',   'EMP', 0),
    ('RESIGNATION_REVIEW', N'審核離職申請單',           'EMP', 0),
    ('RESIGNATION_EXECUTE',N'執行離職原子停權',         'EMP', 1),
    ('USER_READ',          N'檢視系統帳號',             'SEC', 0),
    ('USER_MANAGE',        N'管理帳號與安全狀態',       'SEC', 1),
    ('ROLE_READ',          N'檢視角色與權限矩陣',       'SEC', 0),
    ('ROLE_MANAGE',        N'設定角色與權限矩陣',       'SEC', 1),
    ('ATTENDANCE_READ',    N'查詢考勤打卡紀錄',         'ATT', 0),
    ('ATTENDANCE_MANAGE',  N'考勤排班與異常管理',       'ATT', 0),
    ('LEAVE_APPLY',        N'申請請假與加班',           'ATT', 0),
    ('LEAVE_APPROVE',      N'簽核團隊假單',             'ATT', 0),
    ('SALARY_READ',        N'查詢薪資與勞健保資料',     'PAY', 1),
    ('SALARY_MANAGE',      N'執行薪資結算與調薪',       'PAY', 1),
    ('RECRUIT_READ',       N'檢視招募職缺與履歷',       'REC', 0),
    ('RECRUIT_MANAGE',     N'管理職缺、面試與錄取報到', 'REC', 0)
) AS src (permission_code, permission_name, module_code, is_sensitive)
ON target.permission_code = src.permission_code
WHEN NOT MATCHED THEN
    INSERT (permission_code, permission_name, module_code, is_sensitive, is_active)
    VALUES (src.permission_code, src.permission_name, src.module_code, src.is_sensitive, 1);
GO

MERGE dbo.roles AS target
USING (VALUES
    ('EMPLOYEE',         N'一般職員',                 1),
    ('DEPT_MANAGER',     N'直屬主管',                 1),
    ('SECOND_LEVEL_MGR', N'二級主管／部門最高主管',   1),
    ('RECRUITER',        N'招募人員',                 1),
    ('HR_SPECIALIST',    N'人事與考勤人員',           1),
    ('PAYROLL',          N'薪酬人員',                 1),
    ('HR_MANAGER',       N'人事主管',                 1),
    ('SYS_ADMIN',        N'資訊／MIS（系統管理員）',  1),
    ('GENERAL_AFFAIRS',  N'總務／行政',               1),
    ('FINANCE',          N'財務／會計出納',           1),
    ('GENERAL_MANAGER',  N'總經理',                   1)
) AS src (role_code, role_name, is_protected)
ON target.role_code = src.role_code
WHEN NOT MATCHED THEN
    INSERT (role_code, role_name, is_protected, is_active)
    VALUES (src.role_code, src.role_name, src.is_protected, 1);
GO

-- 重跑時清除舊有 HR_SPECIALIST 之 DEPT_MANAGE / POSITION_MANAGE 綁定（組織架構治理權限收歸管理層）
DELETE rp
FROM dbo.role_permissions rp
INNER JOIN dbo.roles r ON rp.role_id = r.role_id
INNER JOIN dbo.permissions p ON rp.permission_id = p.permission_id
WHERE r.role_code = 'HR_SPECIALIST'
  AND p.permission_code IN ('DEPT_MANAGE', 'POSITION_MANAGE');
GO

INSERT INTO dbo.role_permissions (role_id, permission_id, data_scope)
SELECT r.role_id, p.permission_id, seed.data_scope
FROM (VALUES
    ('EMPLOYEE',         'EMPLOYEE_READ',       'SELF'),
    ('EMPLOYEE',         'ATTENDANCE_READ',     'SELF'),
    ('EMPLOYEE',         'LEAVE_APPLY',         'SELF'),
    ('EMPLOYEE',         'SALARY_READ',         'SELF'),

    ('DEPT_MANAGER',     'DEPT_READ',           'ALL'),
    ('DEPT_MANAGER',     'POSITION_READ',       'ALL'),
    ('DEPT_MANAGER',     'EMPLOYEE_READ',       'DIRECT_REPORTS'),
    ('DEPT_MANAGER',     'RESIGNATION_REVIEW',  'DIRECT_REPORTS'),
    ('DEPT_MANAGER',     'ATTENDANCE_READ',     'DIRECT_REPORTS'),
    ('DEPT_MANAGER',     'LEAVE_APPROVE',       'DIRECT_REPORTS'),
    ('DEPT_MANAGER',     'RECRUIT_READ',        'ASSIGNED'),

    ('SECOND_LEVEL_MGR', 'DEPT_READ',           'ALL'),
    ('SECOND_LEVEL_MGR', 'POSITION_READ',       'ALL'),
    ('SECOND_LEVEL_MGR', 'EMPLOYEE_READ',       'ASSIGNED'),
    ('SECOND_LEVEL_MGR', 'RESIGNATION_REVIEW',  'ASSIGNED'),
    ('SECOND_LEVEL_MGR', 'ATTENDANCE_READ',     'ASSIGNED'),
    ('SECOND_LEVEL_MGR', 'LEAVE_APPROVE',       'ASSIGNED'),
    ('SECOND_LEVEL_MGR', 'RECRUIT_READ',        'ASSIGNED'),

    ('RECRUITER',        'DEPT_READ',           'ALL'),
    ('RECRUITER',        'POSITION_READ',       'ALL'),
    ('RECRUITER',        'RECRUIT_READ',        'ALL'),
    ('RECRUITER',        'RECRUIT_MANAGE',      'ALL'),

    ('HR_SPECIALIST',    'DEPT_READ',           'ALL'),
    ('HR_SPECIALIST',    'POSITION_READ',       'ALL'),
    ('HR_SPECIALIST',    'EMPLOYEE_READ',       'ALL'),
    ('HR_SPECIALIST',    'EMPLOYEE_MANAGE',     'ALL'),
    ('HR_SPECIALIST',    'RESIGNATION_REVIEW',  'ALL'),
    ('HR_SPECIALIST',    'RESIGNATION_EXECUTE', 'ALL'),
    ('HR_SPECIALIST',    'ATTENDANCE_READ',     'ALL'),
    ('HR_SPECIALIST',    'ATTENDANCE_MANAGE',   'ALL'),
    ('HR_SPECIALIST',    'RECRUIT_READ',        'ALL'),

    ('PAYROLL',          'DEPT_READ',           'ALL'),
    ('PAYROLL',          'POSITION_READ',       'ALL'),
    ('PAYROLL',          'EMPLOYEE_READ',       'ALL'),
    ('PAYROLL',          'ATTENDANCE_READ',     'ALL'),
    ('PAYROLL',          'SALARY_READ',         'ALL'),
    ('PAYROLL',          'SALARY_MANAGE',       'ALL'),

    ('HR_MANAGER',       'DEPT_READ',           'ALL'),
    ('HR_MANAGER',       'DEPT_MANAGE',         'ALL'),
    ('HR_MANAGER',       'POSITION_READ',       'ALL'),
    ('HR_MANAGER',       'POSITION_MANAGE',     'ALL'),
    ('HR_MANAGER',       'EMPLOYEE_READ',       'ALL'),
    ('HR_MANAGER',       'HR_ANALYTICS_READ',   'ALL'),
    ('HR_MANAGER',       'RESIGNATION_REVIEW',  'ALL'),
    ('HR_MANAGER',       'RECRUIT_READ',        'ALL'),
    ('HR_MANAGER',       'ATTENDANCE_READ',     'ALL'),
    ('HR_MANAGER',       'LEAVE_APPROVE',       'ASSIGNED'),
    ('HR_MANAGER',       'SALARY_READ',         'ALL'),

    ('SYS_ADMIN',        'USER_READ',           'ALL'),
    ('SYS_ADMIN',        'USER_MANAGE',         'ALL'),
    ('SYS_ADMIN',        'ROLE_READ',           'ALL'),
    ('SYS_ADMIN',        'ROLE_MANAGE',         'ALL'),
    ('SYS_ADMIN',        'DEPT_READ',           'ALL'),
    ('SYS_ADMIN',        'POSITION_READ',       'ALL'),

    ('GENERAL_AFFAIRS',  'DEPT_READ',           'ALL'),
    ('GENERAL_AFFAIRS',  'POSITION_READ',       'ALL'),
    ('GENERAL_AFFAIRS',  'EMPLOYEE_READ',       'ALL'),

    ('FINANCE',          'DEPT_READ',           'ALL'),
    ('FINANCE',          'POSITION_READ',       'ALL'),
    ('FINANCE',          'EMPLOYEE_READ',       'ALL'),
    ('FINANCE',          'SALARY_READ',         'ALL'),

    ('GENERAL_MANAGER',  'DEPT_READ',           'ALL'),
    ('GENERAL_MANAGER',  'DEPT_MANAGE',         'ALL'),
    ('GENERAL_MANAGER',  'POSITION_READ',       'ALL'),
    ('GENERAL_MANAGER',  'POSITION_MANAGE',     'ALL'),
    ('GENERAL_MANAGER',  'EMPLOYEE_READ',       'ALL'),
    ('GENERAL_MANAGER',  'HR_ANALYTICS_READ',   'ALL'),
    ('GENERAL_MANAGER',  'RESIGNATION_REVIEW',  'ALL'),
    ('GENERAL_MANAGER',  'RECRUIT_READ',        'ALL'),
    ('GENERAL_MANAGER',  'LEAVE_APPROVE',       'ALL'),
    ('GENERAL_MANAGER',  'SALARY_READ',         'ALL')
) AS seed (role_code, permission_code, data_scope)
INNER JOIN dbo.roles r ON r.role_code = seed.role_code
INNER JOIN dbo.permissions p ON p.permission_code = seed.permission_code
WHERE NOT EXISTS (
    SELECT 1
    FROM dbo.role_permissions existing
    WHERE existing.role_id = r.role_id
      AND existing.permission_id = p.permission_id
);
GO

/* ============================================================================
 * 4. 預設部門、職位、示範員工與帳號種子資料（冪等建立）
 * ============================================================================ */
MERGE dbo.departments AS target
USING (VALUES
    ('EXEC', N'總經理室',   N'台北總部 12F'),
    ('HR',   N'人力資源部', N'台北總部 8F'),
    ('IT',   N'資訊研發部', N'台北總部 10F'),
    ('FIN',  N'財務會計部', N'台北總部 9F'),
    ('GA',   N'總務行政部', N'台北總部 8F')
) AS src (department_code, department_name, location)
ON target.department_code = src.department_code
WHEN NOT MATCHED THEN
    INSERT (department_code, department_name, location, is_active)
    VALUES (src.department_code, src.department_name, src.location, 1);
GO

MERGE dbo.positions AS target
USING (VALUES
    ('GM',       N'總經理',           N'企業營運決策與跨部門最高核決'),
    ('DIRECTOR', N'研發處長',         N'跨組編制預算與部門最高管理'),
    ('HR_MGR',   N'人資主管',         N'人資政策治理與薪酬招募覆核'),
    ('MGR',      N'部門經理',         N'負責部門營運與第一線團隊人員管理'),
    ('HR_SPEC',  N'人事與考勤專員',   N'負責人事組織、員工生命週期與考勤月結作業'),
    ('REC_SPEC', N'招募專員',         N'負責職缺曝光、履歷篩選與面試報到推進'),
    ('PAY_SPEC', N'薪酬專員',         N'負責核薪勞健保、月度薪資結算與薪資條發布'),
    ('SR_ENG',   N'資深軟體工程師',   N'負責核心系統架構設計與應用開發'),
    ('FIN_SPEC', N'財務會計專員',     N'負責人事費用入帳核對與出納薪轉作業'),
    ('STAFF',    N'總務行政專員',     N'負責實體門禁卡配發、辦公資產管理與行政支援')
) AS src (position_code, position_name, description)
ON target.position_code = src.position_code
WHEN NOT MATCHED THEN
    INSERT (position_code, position_name, description, is_active)
    VALUES (src.position_code, src.position_name, src.description, 1);
GO

IF NOT EXISTS (SELECT 1 FROM dbo.employees)
BEGIN
    DECLARE @deptExec BIGINT = (SELECT department_id FROM dbo.departments WHERE department_code = 'EXEC');
    DECLARE @deptHr   BIGINT = (SELECT department_id FROM dbo.departments WHERE department_code = 'HR');
    DECLARE @deptIt   BIGINT = (SELECT department_id FROM dbo.departments WHERE department_code = 'IT');
    DECLARE @deptFin  BIGINT = (SELECT department_id FROM dbo.departments WHERE department_code = 'FIN');
    DECLARE @deptGa   BIGINT = (SELECT department_id FROM dbo.departments WHERE department_code = 'GA');

    DECLARE @posGm    BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'GM');
    DECLARE @posDir   BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'DIRECTOR');
    DECLARE @posHrMgr BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'HR_MGR');
    DECLARE @posMgr   BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'MGR');
    DECLARE @posHr    BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'HR_SPEC');
    DECLARE @posRec   BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'REC_SPEC');
    DECLARE @posPay   BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'PAY_SPEC');
    DECLARE @posSrEng BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'SR_ENG');
    DECLARE @posFin   BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'FIN_SPEC');
    DECLARE @posStaff BIGINT = (SELECT position_id FROM dbo.positions WHERE position_code = 'STAFF');

    INSERT INTO dbo.employees (employee_no, full_name, gender, email, phone, department_id, position_id, manager_id, hire_date, card_uid, employment_status, emergency_contact_name, emergency_contact_relation, emergency_contact_phone)
    VALUES ('20210104090000010', N'周志遠', 'MALE', N'chihyuan.chou@eeit-hrms.local', '0910-100-010', @deptExec, @posGm, NULL, '2021-01-04', 'CARD-EX-0010', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222');
    DECLARE @empGm BIGINT = SCOPE_IDENTITY();

    INSERT INTO dbo.employees (employee_no, full_name, gender, email, phone, department_id, position_id, manager_id, hire_date, card_uid, employment_status, emergency_contact_name, emergency_contact_relation, emergency_contact_phone)
    VALUES ('20220502090000005', N'許雅筑', 'FEMALE', N'yachu.hsu@eeit-hrms.local', '0918-600-005', @deptHr, @posHrMgr, @empGm, '2022-05-02', 'CARD-HR-0005', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222');
    DECLARE @empHrMgr BIGINT = SCOPE_IDENTITY();

    INSERT INTO dbo.employees (employee_no, full_name, gender, email, phone, department_id, position_id, manager_id, hire_date, card_uid, employment_status, emergency_contact_name, emergency_contact_relation, emergency_contact_phone)
    VALUES ('20220315090000004', N'張哲維', 'MALE', N'chewei.chang@eeit-hrms.local', '0916-500-004', @deptIt, @posDir, @empGm, '2022-03-15', 'CARD-IT-0004', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222');
    DECLARE @empDir BIGINT = SCOPE_IDENTITY();

    INSERT INTO dbo.employees (employee_no, full_name, gender, email, phone, department_id, position_id, manager_id, hire_date, card_uid, employment_status, emergency_contact_name, emergency_contact_relation, emergency_contact_phone)
    VALUES
        ('20240301090000001', N'林雅婷', 'FEMALE', N'yating.lin@eeit-hrms.local', '0912-345-678', @deptHr, @posHr, @empHrMgr, '2024-03-01', 'CARD-HR-0001', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222'),
        ('20240603090000006', N'吳佳穎', 'FEMALE', N'chiaying.wu@eeit-hrms.local', '0920-700-006', @deptHr, @posRec, @empHrMgr, '2024-06-03', 'CARD-HR-0006', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222'),
        ('20240415090000007', N'鄭宇軒', 'MALE', N'yuhsuan.cheng@eeit-hrms.local', '0921-800-007', @deptHr, @posPay, @empHrMgr, '2024-04-15', 'CARD-HR-0007', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222');

    INSERT INTO dbo.employees (employee_no, full_name, gender, email, phone, department_id, position_id, manager_id, hire_date, card_uid, employment_status, emergency_contact_name, emergency_contact_relation, emergency_contact_phone)
    VALUES ('20230715090000002', N'陳建宏', 'MALE', N'chienhung.chen@eeit-hrms.local', '0922-888-168', @deptIt, @posMgr, @empDir, '2023-07-15', 'CARD-IT-0002', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222');
    DECLARE @empMgr BIGINT = SCOPE_IDENTITY();

    INSERT INTO dbo.employees (employee_no, full_name, gender, email, phone, department_id, position_id, manager_id, hire_date, card_uid, employment_status, emergency_contact_name, emergency_contact_relation, emergency_contact_phone)
    VALUES
        ('20250210090000003', N'王小明', 'MALE', N'hsiaoming.wang@eeit-hrms.local', '0933-555-999', @deptIt, @posSrEng, @empMgr, '2025-02-10', 'CARD-IT-0003', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222'),
        ('20240812090000009', N'黃詩涵', 'FEMALE', N'shihhan.huang@eeit-hrms.local', '0926-900-009', @deptFin, @posFin, @empGm, '2024-08-12', 'CARD-FN-0009', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222'),
        ('20240902090000008', N'蔡宗翰', 'MALE', N'tsunghan.tsai@eeit-hrms.local', '0928-010-008', @deptGa, @posStaff, @empGm, '2024-09-02', 'CARD-GA-0008', 'ACTIVE', N'家屬聯絡人', N'配偶', '0900-111-222');

    INSERT INTO dbo.employee_job_histories (employee_id, change_type, effective_date, new_department_id, new_position_id, new_manager_id, reason)
    SELECT e.employee_id, 'HIRE', e.hire_date, e.department_id, e.position_id, e.manager_id, N'系統初始化建檔'
    FROM dbo.employees e;
END;
GO

IF NOT EXISTS (SELECT 1 FROM dbo.user_accounts)
BEGIN
    DECLARE @pwdHash VARCHAR(255) = '$2a$10$Sh0LiHiwCjmaUZk76mDLLO5zMgSK2Zz/WMxBUYSiD4oQiNFC5c/xu'; -- Password@123

    INSERT INTO dbo.user_accounts (employee_id, username, password_hash, is_active, account_locked, security_version, must_change_password)
    VALUES
        (NULL, 'admin',  @pwdHash, 1, 0, 1, 0),
        (NULL, 'admin2', @pwdHash, 1, 0, 1, 0);

    INSERT INTO dbo.user_accounts (employee_id, username, password_hash, is_active, account_locked, security_version, must_change_password)
    SELECT e.employee_id, e.employee_no, @pwdHash, 1, 0, 1, 0
    FROM dbo.employees e;

    INSERT INTO dbo.user_roles (user_id, role_id)
    SELECT u.user_id, r.role_id
    FROM (VALUES
        ('admin',             'SYS_ADMIN'),
        ('admin2',            'SYS_ADMIN'),
        ('20250210090000003', 'EMPLOYEE'),
        ('20230715090000002', 'DEPT_MANAGER'),
        ('20230715090000002', 'EMPLOYEE'),
        ('20220315090000004', 'SECOND_LEVEL_MGR'),
        ('20220315090000004', 'EMPLOYEE'),
        ('20240603090000006', 'RECRUITER'),
        ('20240603090000006', 'EMPLOYEE'),
        ('20240301090000001', 'HR_SPECIALIST'),
        ('20240301090000001', 'EMPLOYEE'),
        ('20240415090000007', 'PAYROLL'),
        ('20240415090000007', 'EMPLOYEE'),
        ('20220502090000005', 'HR_MANAGER'),
        ('20220502090000005', 'EMPLOYEE'),
        ('20240902090000008', 'GENERAL_AFFAIRS'),
        ('20240902090000008', 'EMPLOYEE'),
        ('20240812090000009', 'FINANCE'),
        ('20240812090000009', 'EMPLOYEE'),
        ('20210104090000010', 'GENERAL_MANAGER'),
        ('20210104090000010', 'EMPLOYEE')
    ) AS map (username, role_code)
    INNER JOIN dbo.user_accounts u ON u.username = map.username
    INNER JOIN dbo.roles r ON r.role_code = map.role_code;
END;
GO

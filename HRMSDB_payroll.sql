/* ============================================================================
 * 專案名稱：EEIT HRMS 企業人力資源管理系統
 * 模組範圍：模組 C — 薪酬與保險管理 (Issues #57 ~ #66)
 * 執行前提：請先執行團隊共用基礎表 SQL (建立 HRMSDB 與 dbo.employees 等 14 張基礎表)
 * 設計特性：支援冪等性 (Idempotent)，可安全重複執行；完整對齊外鍵、CHECK 約束與快照機制
 * ============================================================================ */

USE HRMSDB;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;
GO

-- ============================================================================
-- 1. 依外鍵相依反向順序清理舊表（確保可重複乾淨重建）
-- ============================================================================
IF OBJECT_ID('dbo.payroll_input_snapshots', 'U') IS NOT NULL DROP TABLE dbo.payroll_input_snapshots;
IF OBJECT_ID('dbo.payslip_items', 'U')           IS NOT NULL DROP TABLE dbo.payslip_items;
IF OBJECT_ID('dbo.payslips', 'U')                IS NOT NULL DROP TABLE dbo.payslips;
IF OBJECT_ID('dbo.payroll_periods', 'U')         IS NOT NULL DROP TABLE dbo.payroll_periods;
IF OBJECT_ID('dbo.employee_salary_structure_items', 'U') IS NOT NULL DROP TABLE dbo.employee_salary_structure_items;
IF OBJECT_ID('dbo.employee_salary_structures', 'U')      IS NOT NULL DROP TABLE dbo.employee_salary_structures;
IF OBJECT_ID('dbo.employee_insurance_settings', 'U')     IS NOT NULL DROP TABLE dbo.employee_insurance_settings;
IF OBJECT_ID('dbo.insurance_brackets', 'U')      IS NOT NULL DROP TABLE dbo.insurance_brackets;
IF OBJECT_ID('dbo.insurance_rates', 'U')         IS NOT NULL DROP TABLE dbo.insurance_rates;
IF OBJECT_ID('dbo.salary_components', 'U')       IS NOT NULL DROP TABLE dbo.salary_components;
GO

-- ============================================================================
-- 2. [C-01 #57] 薪資加減項主檔 (salary_components)
-- ============================================================================
CREATE TABLE dbo.salary_components (
    component_id   BIGINT IDENTITY(1,1) NOT NULL,
    component_code VARCHAR(50)          NOT NULL,
    component_name NVARCHAR(100)        NOT NULL,
    component_type VARCHAR(30)          NOT NULL, -- EARNING(應發), DEDUCTION(代扣), EMPLOYER_CONTRIBUTION(雇主負擔)
    is_taxable     BIT                  NOT NULL CONSTRAINT DF_sc_taxable   DEFAULT (1),
    is_insurable   BIT                  NOT NULL CONSTRAINT DF_sc_insurable DEFAULT (1),
    default_amount DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_sc_amount    DEFAULT (0.00),
    is_active      BIT                  NOT NULL CONSTRAINT DF_sc_active    DEFAULT (1),
    created_at     DATETIME2(3)         NOT NULL CONSTRAINT DF_sc_created   DEFAULT (SYSDATETIME()),
    updated_at     DATETIME2(3)         NOT NULL CONSTRAINT DF_sc_updated   DEFAULT (SYSDATETIME()),
    CONSTRAINT PK_salary_components      PRIMARY KEY (component_id),
    CONSTRAINT UQ_salary_components_code UNIQUE (component_code),
    CONSTRAINT CK_sc_type                CHECK (component_type IN ('EARNING', 'DEDUCTION', 'EMPLOYER_CONTRIBUTION')),
    CONSTRAINT CK_sc_default_amount      CHECK (default_amount >= 0)
);
GO

-- ============================================================================
-- 3. [C-02 #58] 員工核薪基準版本主表與明細子表 (支援調薪版本化 v1 -> v2)
-- ============================================================================
CREATE TABLE dbo.employee_salary_structures (
    salary_structure_id BIGINT IDENTITY(1,1) NOT NULL,
    employee_id         BIGINT               NOT NULL,
    effective_from      DATE                 NOT NULL,
    effective_to        DATE                 NULL,
    status              VARCHAR(20)          NOT NULL CONSTRAINT DF_ess_status  DEFAULT ('DRAFT'),
    remark              NVARCHAR(500)        NULL,
    version             INT                  NOT NULL CONSTRAINT DF_ess_version DEFAULT (1),
    created_at          DATETIME2(3)         NOT NULL CONSTRAINT DF_ess_created DEFAULT (SYSDATETIME()),
    updated_at          DATETIME2(3)         NOT NULL CONSTRAINT DF_ess_updated DEFAULT (SYSDATETIME()),
    CONSTRAINT PK_employee_salary_structures    PRIMARY KEY (salary_structure_id),
    CONSTRAINT FK_ess_employee                  FOREIGN KEY (employee_id) REFERENCES dbo.employees(employee_id),
    CONSTRAINT UQ_emp_salary_structure_emp_date UNIQUE (employee_id, effective_from),
    CONSTRAINT CK_ess_status                    CHECK (status IN ('DRAFT', 'ACTIVE', 'INACTIVE')),
    CONSTRAINT CK_ess_date_range                CHECK (effective_to IS NULL OR effective_to >= effective_from)
);

CREATE TABLE dbo.employee_salary_structure_items (
    salary_structure_item_id BIGINT IDENTITY(1,1) NOT NULL,
    salary_structure_id      BIGINT               NOT NULL,
    component_id             BIGINT               NOT NULL,
    amount                   DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_essi_amount DEFAULT (0.00),
    remark                   NVARCHAR(255)        NULL,
    CONSTRAINT PK_employee_salary_structure_items PRIMARY KEY (salary_structure_item_id),
    CONSTRAINT FK_structure_items_header          FOREIGN KEY (salary_structure_id) REFERENCES dbo.employee_salary_structures(salary_structure_id) ON DELETE CASCADE,
    CONSTRAINT FK_structure_items_component       FOREIGN KEY (component_id)        REFERENCES dbo.salary_components(component_id),
    CONSTRAINT CK_essi_amount                     CHECK (amount >= 0)
);
GO

-- ============================================================================
-- 4. [C-03 #59] 員工眷屬與勞退自提設定 (dependents 0-3口, voluntary 0-6%)
-- ============================================================================
CREATE TABLE dbo.employee_insurance_settings (
    setting_id             BIGINT IDENTITY(1,1) NOT NULL,
    employee_id            BIGINT               NOT NULL,
    dependents_count       INT                  NOT NULL CONSTRAINT DF_eis_dependents DEFAULT (0),
    voluntary_pension_rate DECIMAL(5, 2)        NOT NULL CONSTRAINT DF_eis_pension    DEFAULT (0.00),
    insured_salary         DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_eis_salary     DEFAULT (50000.00),
    updated_at             DATETIME2(3)         NOT NULL CONSTRAINT DF_eis_updated    DEFAULT (SYSDATETIME()),
    CONSTRAINT PK_employee_insurance_settings PRIMARY KEY (setting_id),
    CONSTRAINT UQ_eis_employee                UNIQUE (employee_id),
    CONSTRAINT FK_eis_employee                FOREIGN KEY (employee_id) REFERENCES dbo.employees(employee_id),
    CONSTRAINT CK_eis_dependents              CHECK (dependents_count BETWEEN 0 AND 3),
    CONSTRAINT CK_eis_pension_rate            CHECK (voluntary_pension_rate >= 0.00 AND voluntary_pension_rate <= 6.00),
    CONSTRAINT CK_eis_insured_salary          CHECK (insured_salary >= 0)
);
GO

-- ============================================================================
-- 5. [C-04 #60] 勞健保投保級距與保險費率
-- ============================================================================
CREATE TABLE dbo.insurance_brackets (
    bracket_id     BIGINT IDENTITY(1,1) NOT NULL,
    insurance_type VARCHAR(20)          NOT NULL, -- LABOR, HEALTH, PENSION
    wage_from      DECIMAL(12, 2)       NOT NULL,
    wage_to        DECIMAL(12, 2)       NOT NULL,
    insured_amount DECIMAL(12, 2)       NOT NULL,
    effective_from DATE                 NOT NULL,
    effective_to   DATE                 NULL,
    CONSTRAINT PK_insurance_brackets PRIMARY KEY (bracket_id),
    CONSTRAINT CK_ib_type            CHECK (insurance_type IN ('LABOR', 'HEALTH', 'PENSION')),
    CONSTRAINT CK_ib_wage_range      CHECK (wage_to >= wage_from)
);

CREATE TABLE dbo.insurance_rates (
    insurance_rate_id BIGINT IDENTITY(1,1) NOT NULL,
    insurance_type    VARCHAR(20)          NOT NULL,
    rate              DECIMAL(8, 4)        NOT NULL,
    employee_ratio    DECIMAL(5, 4)        NOT NULL,
    employer_ratio    DECIMAL(5, 4)        NOT NULL,
    government_ratio  DECIMAL(5, 4)        NOT NULL,
    effective_from    DATE                 NOT NULL,
    effective_to      DATE                 NULL,
    CONSTRAINT PK_insurance_rates PRIMARY KEY (insurance_rate_id),
    CONSTRAINT CK_ir_type         CHECK (insurance_type IN ('LABOR', 'HEALTH', 'PENSION'))
);
GO

-- ============================================================================
-- 6. [C-05 ~ C-10 #61-#66] 薪資週期、電子薪資單、項目標記快照與定案 JSON 快照
-- ============================================================================
CREATE TABLE dbo.payroll_periods (
    period_id    BIGINT IDENTITY(1,1) NOT NULL,
    period_start DATE                 NOT NULL,
    period_end   DATE                 NOT NULL,
    status       VARCHAR(20)          NOT NULL CONSTRAINT DF_pp_status  DEFAULT ('DRAFT'),
    created_at   DATETIME2(3)         NOT NULL CONSTRAINT DF_pp_created DEFAULT (SYSDATETIME()),
    finalized_at DATETIME2(3)         NULL,
    published_at DATETIME2(3)         NULL,
    CONSTRAINT PK_payroll_periods PRIMARY KEY (period_id),
    CONSTRAINT CK_pp_status       CHECK (status IN ('DRAFT', 'FINALIZED', 'PUBLISHED')),
    CONSTRAINT CK_pp_date_range   CHECK (period_end >= period_start)
);

CREATE TABLE dbo.payslips (
    payslip_id       BIGINT IDENTITY(1,1) NOT NULL,
    employee_id      BIGINT               NOT NULL,
    period_id        BIGINT               NOT NULL,
    revision_no      INT                  NOT NULL CONSTRAINT DF_ps_rev       DEFAULT (1),
    status           VARCHAR(20)          NOT NULL CONSTRAINT DF_ps_status    DEFAULT ('DRAFT'),
    is_current       BIT                  NOT NULL CONSTRAINT DF_ps_current   DEFAULT (1),
    gross_amount     DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_ps_gross     DEFAULT (0.00),
    deduction_amount DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_ps_deduction DEFAULT (0.00),
    net_amount       DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_ps_net       DEFAULT (0.00),
    finalized_at     DATETIME2(3)         NULL,
    published_at     DATETIME2(3)         NULL,
    CONSTRAINT PK_payslips          PRIMARY KEY (payslip_id),
    CONSTRAINT FK_payslips_employee FOREIGN KEY (employee_id) REFERENCES dbo.employees(employee_id),
    CONSTRAINT FK_payslips_period   FOREIGN KEY (period_id)   REFERENCES dbo.payroll_periods(period_id),
    CONSTRAINT CK_payslips_status   CHECK (status IN ('DRAFT', 'FINALIZED', 'PUBLISHED'))
);

CREATE TABLE dbo.payslip_items (
    payslip_item_id         BIGINT IDENTITY(1,1) NOT NULL,
    payslip_id              BIGINT               NOT NULL,
    component_id            BIGINT               NULL,
    component_code_snapshot VARCHAR(50)          NOT NULL,
    component_name_snapshot NVARCHAR(100)        NOT NULL,
    item_type               VARCHAR(30)          NOT NULL, -- EARNING, DEDUCTION, EMPLOYER_CONTRIBUTION
    amount                  DECIMAL(12, 2)       NOT NULL CONSTRAINT DF_psi_amount DEFAULT (0.00),
    calculation_basis       NVARCHAR(255)        NULL,
    CONSTRAINT PK_payslip_items        PRIMARY KEY (payslip_item_id),
    CONSTRAINT FK_payslip_items_header FOREIGN KEY (payslip_id) REFERENCES dbo.payslips(payslip_id) ON DELETE CASCADE,
    CONSTRAINT CK_psi_item_type        CHECK (item_type IN ('EARNING', 'DEDUCTION', 'EMPLOYER_CONTRIBUTION'))
);

CREATE TABLE dbo.payroll_input_snapshots (
    snapshot_id   BIGINT IDENTITY(1,1) NOT NULL,
    payslip_id    BIGINT               NOT NULL,
    period_id     BIGINT               NOT NULL,
    revision_no   INT                  NOT NULL,
    snapshot_json NVARCHAR(MAX)        NOT NULL,
    created_at    DATETIME2(3)         NOT NULL CONSTRAINT DF_pis_created DEFAULT (SYSDATETIME()),
    CONSTRAINT PK_payroll_input_snapshots PRIMARY KEY (snapshot_id),
    CONSTRAINT FK_pis_payslip             FOREIGN KEY (payslip_id) REFERENCES dbo.payslips(payslip_id),
    CONSTRAINT FK_pis_period              FOREIGN KEY (period_id)  REFERENCES dbo.payroll_periods(period_id),
    CONSTRAINT CK_pis_json                CHECK (ISJSON(snapshot_json) = 1)
);
GO

-- ============================================================================
-- 7. 初始標準主檔與示範測試資料 (Seed Data)
-- ============================================================================
BEGIN TRANSACTION;

-- (1) 標準薪資加減項主檔
INSERT INTO dbo.salary_components (component_code, component_name, component_type, is_taxable, is_insurable, default_amount, is_active)
VALUES 
('BASE',  N'本薪',     'EARNING',   1, 1, 35000.00, 1),
('MEAL',  N'伙食津貼', 'EARNING',   0, 1,  2400.00, 1),
('TRANS', N'交通津貼', 'EARNING',   1, 1,  1500.00, 1),
('LATE',  N'遲到扣款', 'DEDUCTION', 1, 0,     0.00, 1);

-- (2) 勞健保投保級距表 (含 58,400 驗收測試區間)
INSERT INTO dbo.insurance_brackets (insurance_type, wage_from, wage_to, insured_amount, effective_from)
VALUES 
('LABOR',  0.00,     43900.00,  43900.00, '2026-01-01'),
('LABOR',  43901.00, 999999.00, 45800.00, '2026-01-01'),
('HEALTH', 0.00,     57800.00,  57800.00, '2026-01-01'),
('HEALTH', 57801.00, 60800.00,  60800.00, '2026-01-01'),
('HEALTH', 60801.00, 999999.00, 63800.00, '2026-01-01');

-- (3) 勞健保法定費率與三方負擔比例
INSERT INTO dbo.insurance_rates (insurance_type, rate, employee_ratio, employer_ratio, government_ratio, effective_from)
VALUES 
('LABOR',   0.1150, 0.2000, 0.7000, 0.1000, '2026-01-01'),
('HEALTH',  0.0517, 0.3000, 0.6000, 0.1000, '2026-01-01'),
('PENSION', 0.0600, 0.0000, 1.0000, 0.0000, '2026-01-01');


-- (4) 預設薪資結算週期 (草稿)
INSERT INTO dbo.payroll_periods (period_start, period_end, status)
VALUES ('2026-12-01', '2026-12-31', 'DRAFT');

-- (5) 依 17 碼工號動態綁定示範員工之核薪基準與眷屬自提設定
DECLARE @WangId     BIGINT = (SELECT employee_id  FROM dbo.employees         WHERE employee_no    = '20250210090000003'); -- 王小明
DECLARE @ChenId     BIGINT = (SELECT employee_id  FROM dbo.employees         WHERE employee_no    = '20230715090000002'); -- 陳建宏
DECLARE @BaseCompId BIGINT = (SELECT component_id FROM dbo.salary_components WHERE component_code = 'BASE');
DECLARE @MealCompId BIGINT = (SELECT component_id FROM dbo.salary_components WHERE component_code = 'MEAL');

IF @WangId IS NOT NULL
BEGIN
    INSERT INTO dbo.employee_insurance_settings (employee_id, dependents_count, voluntary_pension_rate, insured_salary)
    VALUES (@WangId, 1, 6.00, 58400.00);

    INSERT INTO dbo.employee_salary_structures (employee_id, effective_from, status, remark, version)
    VALUES (@WangId, '2025-02-10', 'ACTIVE', N'王小明初始核薪基準', 1);

    DECLARE @WangStructId BIGINT = SCOPE_IDENTITY();
    INSERT INTO dbo.employee_salary_structure_items (salary_structure_id, component_id, amount, remark)
    VALUES 
    (@WangStructId, @BaseCompId, 56000.00, N'核定本薪'),
    (@WangStructId, @MealCompId,  2400.00, N'免稅伙食津貼');
END;

IF @ChenId IS NOT NULL
BEGIN
    INSERT INTO dbo.employee_insurance_settings (employee_id, dependents_count, voluntary_pension_rate, insured_salary)
    VALUES (@ChenId, 2, 0.00, 72800.00);
END;

COMMIT TRANSACTION;
GO

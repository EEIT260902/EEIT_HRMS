-- 擴充 employees.employment_status 允許之完整聘僱與在職狀態
IF EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE name = 'CK_employees_status' AND parent_object_id = OBJECT_ID('dbo.employees')
)
BEGIN
    ALTER TABLE dbo.employees DROP CONSTRAINT CK_employees_status;
END;
GO

ALTER TABLE dbo.employees ADD CONSTRAINT CK_employees_status
CHECK (employment_status IN (
    'ACTIVE',           -- 正職
    'PROBATION',        -- 試用期
    'PENDING_ONBOARD',  -- 待報到
    'CONTRACT',         -- 約聘
    'PART_TIME',        -- 兼職
    'INTERN',           -- 實習
    'ON_LEAVE',         -- 留職停薪
    'SUSPENDED',        -- 停職調查
    'RESIGNING',        -- 離職辦理中
    'TERMINATED',       -- 離職
    'RETIRED'           -- 退休
));
GO

/* B-04: idempotency and event timeline indexes for physical card-reader events.
   Run against HRMSDB after dbo.attendance_punches exists. */
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.attendance_punches')
      AND name = N'UX_attendance_punches_1'
)
BEGIN
    CREATE UNIQUE NONCLUSTERED INDEX [UX_attendance_punches_1]
        ON dbo.[attendance_punches] ([source_event_key])
        WHERE [source_event_key] IS NOT NULL;
END;
GO
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.attendance_punches')
      AND name = N'IX_attendance_punches_2'
)
BEGIN
    CREATE NONCLUSTERED INDEX [IX_attendance_punches_2]
        ON dbo.[attendance_punches] ([employee_id], [punched_at]);
END;
GO
IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE object_id = OBJECT_ID(N'dbo.attendance_punches')
      AND name = N'IX_attendance_punches_3'
)
BEGIN
    CREATE NONCLUSTERED INDEX [IX_attendance_punches_3]
        ON dbo.[attendance_punches] ([attendance_id]);
END;
GO

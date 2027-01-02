package com.eeit.hrms.employee.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class EmploymentStatusConstraintInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EmploymentStatusConstraintInitializer.class);

    private final JdbcTemplate jdbcTemplate;

    public EmploymentStatusConstraintInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            String definition = jdbcTemplate.query(
                    "SELECT definition FROM sys.check_constraints WHERE name = 'CK_employees_status' AND parent_object_id = OBJECT_ID('dbo.employees')",
                    rs -> rs.next() ? rs.getString("definition") : null
            );
            if (definition != null && (!definition.contains("RESIGNING") || !definition.contains("PENDING_ONBOARD"))) {
                jdbcTemplate.execute("ALTER TABLE dbo.employees DROP CONSTRAINT CK_employees_status");
                jdbcTemplate.execute("""
                        ALTER TABLE dbo.employees ADD CONSTRAINT CK_employees_status
                        CHECK (employment_status IN (
                            'ACTIVE', 'PROBATION', 'PENDING_ONBOARD', 'CONTRACT', 'PART_TIME',
                            'INTERN', 'ON_LEAVE', 'SUSPENDED', 'RESIGNING', 'TERMINATED', 'RETIRED'
                        ))
                        """);
                log.info("已更新 HRMSDB.employees 之 CK_employees_status 狀態約束，支援完整 11 種員工聘僱狀態。");
            }

            String termDef = jdbcTemplate.query(
                    "SELECT definition FROM sys.check_constraints WHERE name = 'CK_employees_term_req' AND parent_object_id = OBJECT_ID('dbo.employees')",
                    rs -> rs.next() ? rs.getString("definition") : null
            );
            if (termDef != null && !termDef.contains("RETIRED")) {
                jdbcTemplate.execute("ALTER TABLE dbo.employees DROP CONSTRAINT CK_employees_term_req");
                jdbcTemplate.execute("""
                        ALTER TABLE dbo.employees ADD CONSTRAINT CK_employees_term_req
                        CHECK (employment_status NOT IN ('TERMINATED', 'RETIRED') OR termination_date IS NOT NULL)
                        """);
                log.info("已更新 HRMSDB.employees 之 CK_employees_term_req 約束，確保離職與退休皆必填離退日期。");
            }

            Integer genderColLen = jdbcTemplate.queryForObject(
                    "SELECT COL_LENGTH('dbo.employees', 'gender')",
                    Integer.class
            );
            if (genderColLen == null) {
                jdbcTemplate.execute("ALTER TABLE dbo.employees ADD gender VARCHAR(10) NULL");
                log.info("已於 HRMSDB.employees 自動新增 gender（性別）欄位。");
            }

            Integer genderCkCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(1) FROM sys.check_constraints WHERE name = 'CK_employees_gender' AND parent_object_id = OBJECT_ID('dbo.employees')",
                    Integer.class
            );
            if (genderCkCount == null || genderCkCount == 0) {
                jdbcTemplate.execute("""
                        ALTER TABLE dbo.employees ADD CONSTRAINT CK_employees_gender
                        CHECK (gender IS NULL OR gender IN ('MALE', 'FEMALE'))
                        """);
                log.info("已新增 HRMSDB.employees 之 CK_employees_gender 約束（MALE / FEMALE）。");
            }

            jdbcTemplate.update("""
                    UPDATE dbo.employees
                    SET gender = CASE
                        WHEN LOWER(email) IN (
                            'yating.lin@eeit-hrms.local',
                            'yachu.hsu@eeit-hrms.local',
                            'chiaying.wu@eeit-hrms.local',
                            'shihhan.huang@eeit-hrms.local'
                        ) THEN 'FEMALE'
                        ELSE 'MALE'
                    END
                    WHERE gender IS NULL
                    """);

            Integer mustChgColLen = jdbcTemplate.queryForObject(
                    "SELECT COL_LENGTH('dbo.user_accounts', 'must_change_password')",
                    Integer.class
            );
            if (mustChgColLen == null) {
                jdbcTemplate.execute("""
                        ALTER TABLE dbo.user_accounts
                        ADD must_change_password BIT NOT NULL
                            CONSTRAINT DF_user_accounts_must_chg_pwd DEFAULT (0)
                        """);
                log.info("已於 HRMSDB.user_accounts 自動新增 must_change_password 欄位。");
            }

            migrateLegacyNonNumericEmployeeNos();
            syncEmployeeAccountUsernamesToEmployeeNo();
        } catch (Exception ex) {
            log.warn("檢查或更新員工狀態約束時略過: {}", ex.getMessage());
        }
    }

    private void syncEmployeeAccountUsernamesToEmployeeNo() {
        int updated = jdbcTemplate.update("""
                UPDATE u
                SET u.username = e.employee_no
                FROM dbo.user_accounts u
                INNER JOIN dbo.employees e ON u.employee_id = e.employee_id
                WHERE u.username <> e.employee_no
                  AND NOT EXISTS (
                      SELECT 1 FROM dbo.user_accounts u2
                      WHERE u2.username = e.employee_no AND u2.user_id <> u.user_id
                  )
                """);
        if (updated > 0) {
            log.info("已將 {} 筆員工登入帳號（如舊版 hr01/emp01 等）統一更新為對應之純數字員工編號。", updated);
        }
    }

    private void migrateLegacyNonNumericEmployeeNos() {
        record LegacyEmpRow(long employeeId, String employeeNo, LocalDate hireDate) {}

        List<LegacyEmpRow> legacyRows = jdbcTemplate.query(
                """
                SELECT employee_id, employee_no, hire_date
                FROM dbo.employees
                WHERE employee_no COLLATE Latin1_General_BIN2 LIKE '%[^0-9]%'
                ORDER BY employee_id ASC
                """,
                (rs, rowNum) -> {
                    Date d = rs.getDate("hire_date");
                    return new LegacyEmpRow(
                            rs.getLong("employee_id"),
                            rs.getString("employee_no"),
                            d != null ? d.toLocalDate() : LocalDate.now()
                    );
                }
        );

        if (!legacyRows.isEmpty()) {
            Set<String> usedNos = new HashSet<>(jdbcTemplate.query(
                    "SELECT employee_no FROM dbo.employees WHERE employee_no COLLATE Latin1_General_BIN2 NOT LIKE '%[^0-9]%'",
                    (rs, rowNum) -> rs.getString("employee_no")
            ));

            for (LegacyEmpRow row : legacyRows) {
                String oldNo = row.employeeNo() != null ? row.employeeNo().trim() : "";
                String digits = oldNo.replaceAll("\\D", "");
                String datePart = row.hireDate().format(DateTimeFormatter.BASIC_ISO_DATE);

                String candidate;
                if (digits.length() >= 17) {
                    candidate = digits.substring(0, 17);
                } else if (oldNo.toUpperCase().matches("^EMP\\d{4}$")) {
                    candidate = datePart + "09000" + digits;
                } else {
                    candidate = datePart + "0900" + String.format("%05d", row.employeeId() % 100_000L);
                }

                while (usedNos.contains(candidate)) {
                    candidate = new BigInteger(candidate).add(BigInteger.ONE).toString();
                }
                usedNos.add(candidate);
                jdbcTemplate.update(
                        "UPDATE dbo.employees SET employee_no = ? WHERE employee_id = ?",
                        candidate, row.employeeId()
                );
            }
            log.info("已將 {} 筆含英文字母之舊版員工編號自動遷移為 17 碼純數字時間戳格式。", legacyRows.size());
        }

        Integer numCkCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(1) FROM sys.check_constraints WHERE name = 'CK_employees_no_numeric' AND parent_object_id = OBJECT_ID('dbo.employees')",
                Integer.class
        );
        if (numCkCount == null || numCkCount == 0) {
            jdbcTemplate.execute("""
                    ALTER TABLE dbo.employees ADD CONSTRAINT CK_employees_no_numeric
                    CHECK (LEN(employee_no) > 0 AND employee_no COLLATE Latin1_General_BIN2 NOT LIKE '%[^0-9]%')
                    """);
            log.info("已新增 HRMSDB.employees 之 CK_employees_no_numeric 純數字工號約束。");
        }
    }
}

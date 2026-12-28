package com.eeit.hrms.employee.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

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
        } catch (Exception ex) {
            log.warn("檢查或更新 CK_employees_status 約束時略過: {}", ex.getMessage());
        }
    }
}

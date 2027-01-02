package com.eeit.hrms.employee.service;

import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.entity.Department;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.security.service.AuditLogService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final JdbcTemplate jdbcTemplate;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    public DepartmentService(DepartmentRepository departmentRepository,
                             EmployeeRepository employeeRepository,
                             JdbcTemplate jdbcTemplate,
                             CurrentUserProvider currentUserProvider,
                             AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.employeeRepository = employeeRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> findAll() {
        return departmentRepository.findAllByOrderByDepartmentCodeAsc()
                .stream()
                .map(d -> EmployeeMapper.toDepartmentDto(
                        d,
                        employeeRepository.countByDepartment_DepartmentIdAndEmploymentStatusNotIn(
                                d.getDepartmentId(), EmploymentStatus.SEPARATED_CODES)
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> findActive() {
        return departmentRepository.findByIsActiveTrueOrderByDepartmentCodeAsc()
                .stream()
                .map(d -> EmployeeMapper.toDepartmentDto(d, 0L))
                .toList();
    }

    @Transactional
    public DepartmentDto create(DepartmentDto.SaveRequest req) {
        String code = req.departmentCode().trim().toUpperCase();
        if (departmentRepository.existsByDepartmentCodeIgnoreCase(code)) {
            throw new BusinessException("部門代碼 [" + code + "] 已存在，請勿重複建檔");
        }
        Department dept = new Department();
        dept.setDepartmentCode(code);
        dept.setDepartmentName(req.departmentName().trim());
        dept.setLocation(trimToNull(req.location()));
        dept.setIsActive(true);
        Department saved = departmentRepository.save(dept);

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "DEPT_CREATE", "EMP", "departments", String.valueOf(saved.getDepartmentId()),
                "SUCCESS", null, "新增部門: " + saved.getDepartmentCode() + " " + saved.getDepartmentName());
        return EmployeeMapper.toDepartmentDto(saved, 0L);
    }

    @Transactional
    public DepartmentDto update(Long id, DepartmentDto.SaveRequest req) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("找不到部門 ID: " + id));
        String code = req.departmentCode().trim().toUpperCase();
        if (departmentRepository.existsByDepartmentCodeIgnoreCaseAndDepartmentIdNot(code, id)) {
            throw new BusinessException("部門代碼 [" + code + "] 已被其他部門使用");
        }
        dept.setDepartmentCode(code);
        dept.setDepartmentName(req.departmentName().trim());
        dept.setLocation(trimToNull(req.location()));
        Department saved = departmentRepository.save(dept);

        auditLogService.record(currentUserProvider.getCurrentUserId(),
                "DEPT_UPDATE", "EMP", "departments", String.valueOf(saved.getDepartmentId()),
                "SUCCESS", null, "更新部門資料：" + saved.getDepartmentCode() + " " + saved.getDepartmentName());

        long activeCount = employeeRepository.countByDepartment_DepartmentIdAndEmploymentStatusNotIn(
                id, EmploymentStatus.SEPARATED_CODES);
        return EmployeeMapper.toDepartmentDto(saved, activeCount);
    }

    @Transactional
    public DepartmentDto toggleActive(Long id, boolean targetActive) {
        Department dept = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的部門資料"));

        long activeEmployees = employeeRepository.countByDepartment_DepartmentIdAndEmploymentStatusNotIn(
                id, EmploymentStatus.SEPARATED_CODES);
        if (!targetActive) {
            if (activeEmployees > 0) {
                throw new BusinessException("此部門目前尚有 " + activeEmployees + " 位在職同仁，請先完成人員調動後再停用");
            }
            long openJobCount = countOpenJobOpeningsByColumn("department_id", id);
            if (openJobCount > 0) {
                throw new BusinessException("此部門尚有 " + openJobCount + " 筆招募中職缺，請先關閉職缺後再停用");
            }
        }

        dept.setIsActive(targetActive);
        Department saved = departmentRepository.save(dept);
        auditLogService.record(currentUserProvider.getCurrentUserId(),
                targetActive ? "DEPT_ENABLE" : "DEPT_DISABLE", "EMP", "departments",
                String.valueOf(id), "SUCCESS", null,
                (targetActive ? "啟用部門：" : "停用部門：") + saved.getDepartmentCode());
        return EmployeeMapper.toDepartmentDto(saved, activeEmployees);
    }

    private long countOpenJobOpeningsByColumn(String columnName, Long refId) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT CASE WHEN OBJECT_ID('dbo.job_openings', 'U') IS NOT NULL THEN 1 ELSE 0 END",
                Integer.class);
        if (exists == null || exists == 0) {
            return 0L;
        }
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM job_openings WHERE " + columnName + " = ? AND status = 'OPEN'",
                Long.class, refId);
        return count != null ? count : 0L;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

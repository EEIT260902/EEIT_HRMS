package com.eeit.hrms.employee.service;

import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.PositionDto;
import com.eeit.hrms.employee.entity.Employee;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class EmployeeQueryServiceImpl implements EmployeeQueryService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final AvatarStorageService avatarStorageService;

    public EmployeeQueryServiceImpl(EmployeeRepository employeeRepository,
                                    DepartmentRepository departmentRepository,
                                    PositionRepository positionRepository,
                                    AvatarStorageService avatarStorageService) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
        this.avatarStorageService = avatarStorageService;
    }

    @Override
    public Optional<EmployeeSummaryDto> findActiveByCardUid(String cardUid) {
        if (cardUid == null || cardUid.isBlank()) {
            return Optional.empty();
        }
        return employeeRepository.findByCardUidAndStatusIn(cardUid.trim(), EmploymentStatus.CLOCK_IN_ELIGIBLE_CODES)
                .map(this::toSummary);
    }

    @Override
    public List<EmployeeSummaryDto> findDirectReportsByManagerId(Long managerId) {
        if (managerId == null) {
            return List.of();
        }
        return employeeRepository.findActiveDirectReports(managerId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    public Optional<EmployeeSummaryDto> findEmployeeById(Long employeeId) {
        if (employeeId == null) {
            return Optional.empty();
        }
        return employeeRepository.findByIdWithDetails(employeeId)
                .map(this::toSummary);
    }

    @Override
    public List<DepartmentDto> findActiveDepartments() {
        return departmentRepository.findByIsActiveTrueOrderByDepartmentCodeAsc()
                .stream()
                .map(d -> EmployeeMapper.toDepartmentDto(d, 0L))
                .toList();
    }

    @Override
    public List<PositionDto> findActivePositions() {
        return positionRepository.findByIsActiveTrueOrderByPositionCodeAsc()
                .stream()
                .map(p -> EmployeeMapper.toPositionDto(p, 0L))
                .toList();
    }

    @Override
    public List<EmployeeSummaryDto> findActiveEmployees() {
        return employeeRepository.findAllActiveWithDetails()
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    public List<EmployeeSummaryDto> findActiveColleaguesByDepartment(Long departmentId) {
        if (departmentId == null) {
            return List.of();
        }
        return employeeRepository.findActiveByDepartmentId(departmentId)
                .stream()
                .map(this::toSummary)
                .toList();
    }

    @Override
    public List<EmployeeSummaryDto> findApprovalChain(Long applicantEmployeeId) {
        if (applicantEmployeeId == null) {
            return List.of();
        }
        List<EmployeeSummaryDto> chain = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        visited.add(applicantEmployeeId);

        Employee current = employeeRepository.findByIdWithDetails(applicantEmployeeId).orElse(null);
        while (current != null && current.getManager() != null) {
            Long mgrId = current.getManager().getEmployeeId();
            if (!visited.add(mgrId)) {
                break;
            }
            Employee mgr = employeeRepository.findByIdWithDetails(mgrId).orElse(null);
            if (mgr == null || EmploymentStatus.isSeparatedCode(mgr.getEmploymentStatus())) {
                break;
            }
            chain.add(toSummary(mgr));
            current = mgr;
        }
        return chain;
    }

    private EmployeeSummaryDto toSummary(Employee emp) {
        return EmployeeMapper.toEmployeeSummaryDto(
                emp,
                avatarStorageService.resolveEmployeeAvatarUrl(emp.getEmployeeId())
        );
    }
}

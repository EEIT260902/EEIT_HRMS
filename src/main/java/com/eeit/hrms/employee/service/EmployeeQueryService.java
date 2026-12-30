package com.eeit.hrms.employee.service;

import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.PositionDto;

import java.util.List;
import java.util.Optional;

public interface EmployeeQueryService {

    Optional<EmployeeSummaryDto> findActiveByCardUid(String cardUid);

    List<EmployeeSummaryDto> findDirectReportsByManagerId(Long managerId);

    Optional<EmployeeSummaryDto> findEmployeeById(Long employeeId);

    List<DepartmentDto> findActiveDepartments();

    List<PositionDto> findActivePositions();

    List<EmployeeSummaryDto> findActiveEmployees();

    List<EmployeeSummaryDto> findActiveColleaguesByDepartment(Long departmentId);

    List<EmployeeSummaryDto> findApprovalChain(Long applicantEmployeeId);
}

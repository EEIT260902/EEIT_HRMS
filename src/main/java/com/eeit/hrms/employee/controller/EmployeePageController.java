package com.eeit.hrms.employee.controller;

import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.dto.JobHistoryDto;
import com.eeit.hrms.employee.service.DepartmentService;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.employee.service.EmployeeService;
import com.eeit.hrms.employee.service.PositionService;
import com.eeit.hrms.employee.service.ResignationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Arrays;
import java.util.List;

@Controller
@RequestMapping("/employee")
public class EmployeePageController {

    private final DepartmentService departmentService;
    private final PositionService positionService;
    private final EmployeeService employeeService;
    private final EmployeeQueryService employeeQueryService;
    private final ResignationService resignationService;
    private final CurrentUserProvider currentUserProvider;

    public EmployeePageController(DepartmentService departmentService,
                                  PositionService positionService,
                                  EmployeeService employeeService,
                                  EmployeeQueryService employeeQueryService,
                                  ResignationService resignationService,
                                  CurrentUserProvider currentUserProvider) {
        this.departmentService = departmentService;
        this.positionService = positionService;
        this.employeeService = employeeService;
        this.employeeQueryService = employeeQueryService;
        this.resignationService = resignationService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/departments")
    @PreAuthorize("hasAnyAuthority('DEPT_READ','DEPT_MANAGE')")
    public String departmentsPage(Model model) {
        model.addAttribute("departments", departmentService.findAll());
        return "employee/departments";
    }

    @GetMapping("/positions")
    @PreAuthorize("hasAnyAuthority('POSITION_READ','POSITION_MANAGE')")
    public String positionsPage(Model model) {
        model.addAttribute("positions", positionService.findAll());
        return "employee/positions";
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyAuthority('EMPLOYEE_READ','EMPLOYEE_MANAGE')")
    public String employeesPage(@RequestParam(defaultValue = "employees") String tab, Model model) {
        List<EmployeeSummaryDto> visibleEmployees = employeeService.findVisibleEmployees();
        List<DepartmentDto> activeDepartments = employeeQueryService.findActiveDepartments();
        List<JobHistoryDto> companyHistories = employeeService.findVisibleCompanyHistories(visibleEmployees);
        boolean canManageEmp = currentUserProvider.hasAuthority("EMPLOYEE_MANAGE");

        model.addAttribute("activeTab", tab);
        model.addAttribute("employees", visibleEmployees);
        model.addAttribute("analytics", employeeService.buildAnalytics(visibleEmployees, activeDepartments, companyHistories));
        model.addAttribute("companyHistories", companyHistories);
        model.addAttribute("activeDepartments", activeDepartments);
        model.addAttribute("activePositions", canManageEmp ? employeeQueryService.findActivePositions() : List.of());
        model.addAttribute("activeManagers", canManageEmp ? employeeQueryService.findActiveEmployees() : List.of());
        model.addAttribute("allStatuses", EmploymentStatus.values());
        model.addAttribute("editableStatuses", Arrays.stream(EmploymentStatus.values())
                .filter(s -> !s.isSeparated())
                .toList());
        return "employee/employees";
    }

    @GetMapping("/profile")
    public String profilePage(Model model) {
        if (currentUserProvider.getCurrentEmployeeId() != null) {
            model.addAttribute("profile", employeeService.getCurrentEmployeeProfile());
            model.addAttribute("histories", employeeService.getJobHistories(currentUserProvider.getCurrentEmployeeId()));
        }
        return "employee/profile";
    }

    @GetMapping("/resignations")
    public String resignationsPage(Model model) {
        model.addAttribute("resignations", resignationService.findVisibleRequests());
        return "employee/resignations";
    }
}

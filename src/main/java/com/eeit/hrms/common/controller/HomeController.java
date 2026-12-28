package com.eeit.hrms.common.controller;

import com.eeit.hrms.common.dto.DashboardSummaryDto;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.employee.repository.ResignationRequestRepository;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.security.repository.UserAccountRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.ArrayList;
import java.util.List;

@Controller
public class HomeController {

    private final CurrentUserProvider currentUserProvider;
    private final EmployeeQueryService employeeQueryService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final ResignationRequestRepository resignationRepository;
    private final UserAccountRepository userAccountRepository;

    public HomeController(CurrentUserProvider currentUserProvider,
                          EmployeeQueryService employeeQueryService,
                          EmployeeRepository employeeRepository,
                          DepartmentRepository departmentRepository,
                          PositionRepository positionRepository,
                          ResignationRequestRepository resignationRepository,
                          UserAccountRepository userAccountRepository) {
        this.currentUserProvider = currentUserProvider;
        this.employeeQueryService = employeeQueryService;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
        this.resignationRepository = resignationRepository;
        this.userAccountRepository = userAccountRepository;
    }

    @GetMapping("/")
    public String index(Model model) {
        if (currentUserProvider.hasAuthority("ROLE_SYS_ADMIN")) {
            return "redirect:/admin";
        }

        Long empId = currentUserProvider.getCurrentEmployeeId();
        EmployeeSummaryDto selfEmp = empId != null
                ? employeeQueryService.findEmployeeById(empId).orElse(null)
                : null;

        long directReports = empId != null
                ? employeeRepository.countByManager_EmployeeIdAndEmploymentStatusNotIn(empId, EmploymentStatus.SEPARATED_CODES)
                : 0L;

        long pendingResign = resignationRepository.countByStatus("PENDING");
        long approvedResign = resignationRepository.countByStatus("APPROVED");

        DashboardSummaryDto summary = new DashboardSummaryDto(
                selfEmp != null ? selfEmp.employeeNo() : null,
                selfEmp != null ? selfEmp.departmentName() : null,
                selfEmp != null ? selfEmp.positionName() : null,
                employeeRepository.countByEmploymentStatusNotIn(EmploymentStatus.SEPARATED_CODES),
                departmentRepository.countByIsActiveTrue(),
                positionRepository.countByIsActiveTrue(),
                pendingResign,
                approvedResign,
                directReports,
                userAccountRepository.countByIsActiveTrue()
        );
        model.addAttribute("dashboardSummary", summary);
        model.addAttribute("systemTodos", buildSystemTodos(selfEmp, pendingResign, approvedResign));
        return "index";
    }

    private List<SystemTodoItem> buildSystemTodos(EmployeeSummaryDto selfEmp,
                                                  long pendingResign,
                                                  long approvedResign) {
        List<SystemTodoItem> todos = new ArrayList<>();
        if (currentUserProvider.hasAuthority("RESIGNATION_REVIEW") && pendingResign > 0) {
            todos.add(new SystemTodoItem(
                    "離職申請待審核（" + pendingResign + " 件）",
                    "請確認團隊成員之離職事由與交接安排",
                    "人事簽核",
                    "/employee/resignations",
                    "warning"
            ));
        }
        if (currentUserProvider.hasAuthority("RESIGNATION_EXECUTE") && approvedResign > 0) {
            todos.add(new SystemTodoItem(
                    "待辦理離職生效作業（" + approvedResign + " 件）",
                    "於最後在職日辦理狀態結案、門禁卡解除與帳號停用",
                    "人事作業",
                    "/employee/resignations",
                    "danger"
            ));
        }
        if (selfEmp != null && (selfEmp.emergencyContactPhone() == null || selfEmp.emergencyContactPhone().isBlank())) {
            todos.add(new SystemTodoItem(
                    "補齊個人緊急聯絡人電話",
                    "請前往個人資料維護頁面確認緊急聯絡資訊完整性",
                    "個人提醒",
                    "/employee/profile",
                    "info"
            ));
        }
        return todos;
    }

    public record SystemTodoItem(String title, String description, String tag, String link, String tone) {
    }
}

package com.eeit.hrms.common.controller;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.eeit.hrms.common.dto.DashboardSummaryDto;
import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.dto.LeaveBalanceItemDto;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.service.LeaveBalanceSummaryProvider;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.EmploymentStatus;
import com.eeit.hrms.employee.repository.DepartmentRepository;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import com.eeit.hrms.employee.repository.PositionRepository;
import com.eeit.hrms.employee.repository.ResignationRequestRepository;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.security.repository.UserAccountRepository;

@Controller
public class HomeController {

    private final CurrentUserProvider currentUserProvider;
    private final EmployeeQueryService employeeQueryService;
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final ResignationRequestRepository resignationRepository;
    private final UserAccountRepository userAccountRepository;
    private final ObjectProvider<LeaveBalanceSummaryProvider> leaveBalanceProvider;

    public HomeController(CurrentUserProvider currentUserProvider,
                          EmployeeQueryService employeeQueryService,
                          EmployeeRepository employeeRepository,
                          DepartmentRepository departmentRepository,
                          PositionRepository positionRepository,
                          ResignationRequestRepository resignationRepository,
                          UserAccountRepository userAccountRepository,
                          ObjectProvider<LeaveBalanceSummaryProvider> leaveBalanceProvider) {
        this.currentUserProvider = currentUserProvider;
        this.employeeQueryService = employeeQueryService;
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
        this.positionRepository = positionRepository;
        this.resignationRepository = resignationRepository;
        this.userAccountRepository = userAccountRepository;
        this.leaveBalanceProvider = leaveBalanceProvider;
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

        DataScope reviewScope = currentUserProvider.getDataScope("RESIGNATION_REVIEW");
        long pendingResign;
        if (currentUserProvider.hasAuthority("RESIGNATION_EXECUTE") || reviewScope == DataScope.ALL) {
            pendingResign = resignationRepository.countByStatus("PENDING");
        } else if (reviewScope == DataScope.ASSIGNED && empId != null) {
            Long deptId = selfEmp != null ? selfEmp.departmentId() : null;
            pendingResign = resignationRepository.countByAssignedScopeAndStatus(empId, deptId, "PENDING");
        } else if (reviewScope == DataScope.DIRECT_REPORTS && empId != null) {
            pendingResign = resignationRepository.countByEmployee_Manager_EmployeeIdAndStatus(empId, "PENDING");
        } else {
            pendingResign = 0L;
        }
        long approvedResign = currentUserProvider.hasAuthority("RESIGNATION_EXECUTE")
                ? resignationRepository.countByStatus("APPROVED")
                : 0L;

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

        LocalDate today = LocalDate.now();
        populateTenureAttributes(selfEmp, today, model);

        model.addAttribute("selfEmployee", selfEmp);
        model.addAttribute("leaveBalances", resolveLeaveBalances(selfEmp));
        model.addAttribute("availableShortcuts", buildAvailableShortcuts(empId));
        model.addAttribute("dashboardSummary", summary);
        return "index";
    }

    @GetMapping("/api/common/calendar/events")
    @ResponseBody
    public List<CalendarEventDto> calendarEvents(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {

        return List.of();
    }

    private void populateTenureAttributes(EmployeeSummaryDto selfEmp, LocalDate today, Model model) {
        if (selfEmp == null || selfEmp.hireDate() == null) {
            model.addAttribute("hasTenureCard", false);
            return;
        }
        LocalDate hireDate = selfEmp.hireDate();
        Period tenure = hireDate.isAfter(today) ? Period.ZERO : Period.between(hireDate, today);
        int years = tenure.getYears();
        int months = tenure.getMonths();
        int days = tenure.getDays();

        String tenureText;
        if (years > 0) {
            tenureText = months > 0 ? (years + " 年 " + months + " 個月") : (years + " 年");
        } else if (months > 0) {
            tenureText = months + " 個月";
        } else {
            tenureText = Math.max(0, days) + " 天";
        }

        int totalMonths = years * 12 + months;
        int tenureMilestonePct = totalMonths < 6
                ? Math.min(100, Math.round(totalMonths * 100f / 6f))
                : Math.min(100, Math.round(((totalMonths % 12) == 0 ? 12 : (totalMonths % 12)) * 100f / 12f));

        model.addAttribute("hasTenureCard", true);
        model.addAttribute("tenureHireDate", hireDate);
        model.addAttribute("tenureText", tenureText);
        model.addAttribute("tenureMilestonePct", tenureMilestonePct);
    }

    private List<ShortcutOptionItem> buildAvailableShortcuts(Long empId) {
        List<ShortcutOptionItem> list = new ArrayList<>();
        boolean canManageEmp = currentUserProvider.hasAuthority("EMPLOYEE_MANAGE");
        DataScope empReadScope = currentUserProvider.getDataScope("EMPLOYEE_READ");
        boolean isHrScope = canManageEmp || empReadScope == DataScope.ALL;
        boolean isTeamScope = !isHrScope && (empReadScope == DataScope.DIRECT_REPORTS || empReadScope == DataScope.ASSIGNED);

        if (empId != null) {
            list.add(new ShortcutOptionItem(
                    "profile", "個人服務", "個人資料維護",
                    "更新聯絡電話與緊急聯絡人",
                    "/employee/profile", "bi-person-vcard", !isHrScope && !isTeamScope
            ));
        }

        if (canManageEmp || currentUserProvider.hasAuthority("EMPLOYEE_READ")) {
            String title = canManageEmp ? "員工資料管理" : (isHrScope ? "員工名冊查詢" : (isTeamScope ? "團隊成員名冊" : "個人任職查詢"));
            String desc = canManageEmp
                    ? "員工建檔、批次匯入與異動管理"
                    : (isHrScope ? "查詢在職名冊與組織架構"
                    : (isTeamScope ? "檢視團隊名單、組織與異動紀錄" : "查詢個人任職資料與異動紀錄"));
            list.add(new ShortcutOptionItem(
                    "emp_dir", isHrScope || isTeamScope ? "人事與組織" : "個人服務",
                    title, desc, "/employee/employees", "bi-people", true
            ));
        }

        if (currentUserProvider.hasAuthority("ATTENDANCE_READ") || currentUserProvider.hasAuthority("LEAVE_APPLY")) {
            list.add(new ShortcutOptionItem(
                    "attendance_self", "出勤與差假", "出勤打卡與請假",
                    "查詢出勤紀錄、申請請假與加班",
                    "/attendance", "bi-clock-history", !isHrScope
            ));
        }

        if (currentUserProvider.hasAuthority("LEAVE_APPROVE")) {
            list.add(new ShortcutOptionItem(
                    "leave_approve", "出勤與差假", "假單與加班簽核",
                    "審核團隊請假、加班與補卡申請",
                    "/attendance/approvals", "bi-clipboard2-check", true
            ));
        }

        if (currentUserProvider.hasAuthority("ATTENDANCE_MANAGE")) {
            list.add(new ShortcutOptionItem(
                    "attendance_manage", "出勤與差假", "考勤排班與月結",
                    "班別排班、異常處理與考勤月結",
                    "/attendance/manage", "bi-calendar2-range", true
            ));
        }

        if (currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            list.add(new ShortcutOptionItem(
                    "payroll_manage", "薪資與保險", "薪資結算與管理",
                    "維護薪資保險、月度計薪與發放",
                    "/payroll", "bi-cash-coin", true
            ));
        } else if (currentUserProvider.hasAuthority("SALARY_READ")) {
            boolean isOrgSalaryView = currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
            list.add(new ShortcutOptionItem(
                    "payroll_read", "薪資與保險",
                    isOrgSalaryView ? "薪資清冊查詢" : "個人薪資單",
                    isOrgSalaryView ? "查詢月度薪資總表與費用明細" : "查閱個人每月薪資明細",
                    "/payroll", "bi-receipt", !isTeamScope
            ));
        }

        if (currentUserProvider.hasAuthority("RECRUIT_MANAGE") || currentUserProvider.hasAuthority("RECRUIT_READ")) {
            boolean canManageRecruit = currentUserProvider.hasAuthority("RECRUIT_MANAGE");
            list.add(new ShortcutOptionItem(
                    "recruitment", "招募與任用",
                    canManageRecruit ? "招募與報到管理" : "職缺與招募查詢",
                    canManageRecruit ? "管理職缺、履歷篩選、面試與報到" : "查詢部門職缺與面試進度",
                    "/recruitment", "bi-megaphone", canManageRecruit
            ));
        }

        if (currentUserProvider.hasAuthority("DEPT_MANAGE") || currentUserProvider.hasAuthority("DEPT_READ")) {
            boolean canManageDept = currentUserProvider.hasAuthority("DEPT_MANAGE");
            list.add(new ShortcutOptionItem(
                    "departments", "人事與組織",
                    canManageDept ? "部門管理" : "部門架構查詢",
                    "查詢或維護部門與辦公地點",
                    "/employee/departments", "bi-diagram-3", canManageDept
            ));
        }

        if (currentUserProvider.hasAuthority("POSITION_MANAGE") || currentUserProvider.hasAuthority("POSITION_READ")) {
            boolean canManagePos = currentUserProvider.hasAuthority("POSITION_MANAGE");
            list.add(new ShortcutOptionItem(
                    "positions", "人事與組織",
                    canManagePos ? "職位管理" : "職位目錄查詢",
                    "查詢或維護職稱與職責說明",
                    "/employee/positions", "bi-briefcase", false
            ));
        }

        if (currentUserProvider.hasAuthority("RESIGNATION_REVIEW") || currentUserProvider.hasAuthority("RESIGNATION_EXECUTE")) {
            list.add(new ShortcutOptionItem(
                    "resignations", "人事與組織", "離職審核與生效",
                    "審核離職申請與辦理離職作業",
                    "/employee/resignations", "bi-person-dash", false
            ));
        } else if (empId != null) {
            list.add(new ShortcutOptionItem(
                    "resignations", "個人服務", "離職申請與查詢",
                    "提出離職申請與查詢簽核進度",
                    "/employee/resignations", "bi-door-open", false
            ));
        }

        return list;
    }

    private List<LeaveBalanceItemDto> resolveLeaveBalances(EmployeeSummaryDto selfEmp) {
        if (selfEmp == null) {
            return List.of();
        }

        LeaveBalanceSummaryProvider provider = leaveBalanceProvider.getIfAvailable();
        if (provider != null) {
            List<LeaveBalanceItemDto> items = provider.getPersonalLeaveBalances(selfEmp.employeeId(), selfEmp.hireDate());
            return items != null ? items : List.of();
        }
        return List.of();
    }

    public record ShortcutOptionItem(String key, String category, String title, String description,
                                     String url, String iconClass, boolean defaultSelected) {
    }

    public record CalendarEventDto(
            String id,
            String title,
            String date,
            String shortLabel,
            String tagClass,
            String category,
            String categoryLabel,
            String statusLabel,
            String timeLabel,
            String detail,
            String linkUrl
    ) {
    }
}

package com.eeit.hrms.attendance.controller;

import java.time.LocalDate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.eeit.hrms.attendance.service.LeaveService;
import com.eeit.hrms.common.security.CurrentUserProvider;

@Controller
@RequestMapping("/attendance")
public class LeavePageController {

    private final LeaveService leaveService;
    private final CurrentUserProvider currentUserProvider;

    public LeavePageController(
            LeaveService leaveService,
            CurrentUserProvider currentUserProvider) {
        this.leaveService = leaveService;
        this.currentUserProvider = currentUserProvider;
    }

    /**
     * [B-08 / B-09 / B-10] 個人假別額度與請假申請頁面
     */
    @GetMapping("/leaves")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public String myLeavesPage(Model model) {
        int currentYear = LocalDate.now(LeaveService.TAIPEI_ZONE).getYear();
        model.addAttribute("activeMenu", "attendance-leaves");
        model.addAttribute("currentYear", currentYear);

        var types = leaveService.getActiveLeaveTypes();
        model.addAttribute("leaveTypes", types != null ? types : java.util.Collections.emptyList());

        Long empId = currentUserProvider.getCurrentEmployeeId();
        if (empId != null) {
            var bals = leaveService.getPersonalBalances(empId, currentYear);
            model.addAttribute("balances", bals != null ? bals : java.util.Collections.emptyList());
        } else {
            model.addAttribute("balances", java.util.Collections.emptyList());
        }

        return "attendance/leaves";
    }

    /** [B-01] 假別維護頁面。 */
    @GetMapping("/leave-types")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public String leaveTypesPage(Model model) {
        model.addAttribute("activeMenu", "attendance-leave-types");
        return "attendance/leave-types";
    }

    /** [B-02] 員工年度假別額度管理頁面。 */
    @GetMapping("/leave-balances")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public String leaveBalancesPage(Model model) {
        model.addAttribute("activeMenu", "attendance-leave-balances");
        model.addAttribute("currentYear", LocalDate.now(LeaveService.TAIPEI_ZONE).getYear());
        return "attendance/leave-balances";
    }

    /**
     * [B-12 / B-13] 主管假勤簽核頁面
     */
    @GetMapping("/approvals")
    @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public String approvalsPage(Model model) {
        model.addAttribute("activeMenu", "attendance-approvals");
        return "attendance/approvals";
    }
}

package com.eeit.hrms.attendance.controller;

import java.time.YearMonth;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.eeit.hrms.attendance.service.AttendanceService;
import com.eeit.hrms.common.security.CurrentUserProvider;

@Controller
@RequestMapping("/attendance")
public class AttendancePageController {

    private final AttendanceService attendanceService;
    private final CurrentUserProvider currentUserProvider;

    public AttendancePageController(
            AttendanceService attendanceService,
            CurrentUserProvider currentUserProvider) {
        this.attendanceService = attendanceService;
        this.currentUserProvider = currentUserProvider;
    }

    /**
     * [B-05 / B-06] 考勤打卡與個人出勤紀錄主頁面
     */
    @GetMapping({"", "/", "/records"})
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public String attendancePage(Model model) {
        model.addAttribute("pageTitle", "考勤打卡與紀錄");
        model.addAttribute("activeMenu", "attendance");
        model.addAttribute("currentMonth", YearMonth.now(AttendanceService.TAIPEI_ZONE).toString());

        Long empId = currentUserProvider.getCurrentEmployeeId();
        if (empId != null) {
            model.addAttribute("todayStatus", attendanceService.getTodayStatus(empId));
        }

        return "attendance/records";
    }
}

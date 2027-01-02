package com.eeit.hrms.attendance.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/attendance")
public class ShiftManagementPageController {
    @GetMapping("/shifts")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public String shiftsPage() { return "attendance/shifts"; }

    @GetMapping("/shift-assignments")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public String shiftAssignmentsPage() { return "attendance/shift-assignments"; }
}

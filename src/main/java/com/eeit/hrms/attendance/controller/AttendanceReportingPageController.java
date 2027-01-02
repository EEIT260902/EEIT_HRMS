package com.eeit.hrms.attendance.controller;
import java.time.YearMonth;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import com.eeit.hrms.attendance.service.AttendanceService;
@Controller @RequestMapping("/attendance")
public class AttendanceReportingPageController {
 @GetMapping("/settlement") @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
 public String page(Model model){model.addAttribute("activeMenu","settlement");model.addAttribute("currentMonth",YearMonth.now(AttendanceService.TAIPEI_ZONE).minusMonths(1).toString());return "attendance/settlement";}
}

package com.eeit.hrms.attendance.controller;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
@Controller @RequestMapping("/attendance")
public class OvertimePageController {
    @GetMapping("/overtime") @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public String page(Model model){model.addAttribute("activeMenu","attendance-overtime");model.addAttribute("pageTitle","加班申請");return "attendance/overtime";}
}

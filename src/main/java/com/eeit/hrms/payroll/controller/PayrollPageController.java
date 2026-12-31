package com.eeit.hrms.payroll.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PayrollPageController {

    @GetMapping({"/payroll", "/payroll/"})
    public String index() {
        return "redirect:/payroll/components";
    }
}

package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PayrollPageController {

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping({"/payroll", "/payroll/"})
    public String index() {
        boolean canAccessAdmin = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        if (!canAccessAdmin) {
            return "redirect:/payroll/my-pay";
        }
        return "redirect:/payroll/components";
    }
}

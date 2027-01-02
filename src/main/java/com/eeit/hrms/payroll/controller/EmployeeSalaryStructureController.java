package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.payroll.entity.EmployeeSalaryStructure;
import com.eeit.hrms.payroll.service.EmployeeSalaryStructureService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/payroll/salary-versions")
public class EmployeeSalaryStructureController {

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public String salaryVersionsPage() {
        boolean canAccess = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        return canAccess ? "payroll/salary-versions" : "redirect:/payroll/my-pay";
    }
}

@RestController
@RequestMapping("/api/payroll/salary-versions")
class EmployeeSalaryStructureApiController {

    @Autowired
    private EmployeeSalaryStructureService structureService;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public ResponseEntity<?> getAll() {
        boolean canRead = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        if (!canRead) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權檢視核薪基準"));
        }
        return ResponseEntity.ok(structureService.getAllStructures());
    }

    @PostMapping
    public ResponseEntity<?> save(@RequestBody EmployeeSalaryStructure structure) {
        if (!currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權變更核薪基準"));
        }
        try {
            EmployeeSalaryStructure saved = structureService.saveStructure(structure);
            return ResponseEntity.ok(Map.of("message", "核薪版本儲存成功 (v" + saved.getVersion() + ")", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}

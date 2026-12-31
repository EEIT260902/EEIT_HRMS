package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.payroll.entity.EmployeeSalaryStructure;
import com.eeit.hrms.payroll.service.EmployeeSalaryStructureService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payroll/salary-versions")
public class EmployeeSalaryStructureController {

    @GetMapping
    public String salaryVersionsPage() {
        return "payroll/salary-versions";
    }
}

@RestController
@RequestMapping("/api/payroll/salary-versions")
class EmployeeSalaryStructureApiController {

    @Autowired
    private EmployeeSalaryStructureService structureService;

    @GetMapping
    public ResponseEntity<List<EmployeeSalaryStructure>> getAll() {
        return ResponseEntity.ok(structureService.getAllStructures());
    }

    @PostMapping
    public ResponseEntity<?> save(@RequestBody EmployeeSalaryStructure structure) {
        try {
            EmployeeSalaryStructure saved = structureService.saveStructure(structure);
            return ResponseEntity.ok(Map.of("message", "核薪版本儲存成功 (v" + saved.getVersion() + ")", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

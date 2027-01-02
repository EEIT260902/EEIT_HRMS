package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.payroll.entity.SalaryComponent;
import com.eeit.hrms.payroll.service.SalaryComponentService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payroll/components")
public class SalaryComponentController {

    @GetMapping
    public String componentsPage() {
        return "payroll/components";
    }
}

@RestController
@RequestMapping("/api/payroll/components")
class SalaryComponentApiController {

    @Autowired
    private SalaryComponentService componentService;

    @GetMapping
    public ResponseEntity<List<SalaryComponent>> getAll() {
        return ResponseEntity.ok(componentService.getAllComponents());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody SalaryComponent component) {
        try {
            SalaryComponent saved = componentService.saveComponent(component);
            return ResponseEntity.ok(Map.of("message", "儲存成功", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id) {
        try {
            componentService.deleteComponent(id);
            return ResponseEntity.ok(Map.of("message", "刪除成功"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.payroll.entity.EmployeeInsuranceSetting;
import com.eeit.hrms.payroll.service.EmployeeInsuranceSettingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payroll/insurance-settings")
public class EmployeeInsuranceSettingController {

    @GetMapping
    public String settingsPage() {
        return "payroll/insurance-settings";
    }
}

@RestController
@RequestMapping("/api/payroll/insurance-settings")
class EmployeeInsuranceSettingApiController {

    @Autowired
    private EmployeeInsuranceSettingService settingService;

    @GetMapping
    public ResponseEntity<List<EmployeeInsuranceSetting>> getAll() {
        return ResponseEntity.ok(settingService.getAllSettings());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody EmployeeInsuranceSetting setting) {
        try {
            EmployeeInsuranceSetting saved = settingService.saveSetting(setting);
            return ResponseEntity.ok(Map.of("message", "眷屬與勞退設定已儲存", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
} 

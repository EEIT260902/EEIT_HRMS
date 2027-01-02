package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.payroll.entity.EmployeeInsuranceSetting;
import com.eeit.hrms.payroll.service.EmployeeInsuranceSettingService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/payroll/insurance-settings")
public class EmployeeInsuranceSettingController {

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public String settingsPage() {
        boolean canAccess = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        return canAccess ? "payroll/insurance-settings" : "redirect:/payroll/my-pay";
    }
}

@RestController
@RequestMapping("/api/payroll/insurance-settings")
class EmployeeInsuranceSettingApiController {

    @Autowired
    private EmployeeInsuranceSettingService settingService;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public ResponseEntity<?> getAll() {
        boolean canRead = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        if (!canRead) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權檢視員工投保設定"));
        }
        return ResponseEntity.ok(settingService.getAllSettings());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody EmployeeInsuranceSetting setting) {
        if (!currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權變更員工投保設定"));
        }
        try {
            EmployeeInsuranceSetting saved = settingService.saveSetting(setting);
            return ResponseEntity.ok(Map.of("message", "眷屬與勞退設定已儲存", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}

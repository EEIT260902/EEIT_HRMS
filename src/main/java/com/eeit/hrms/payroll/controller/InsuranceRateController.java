package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.payroll.entity.InsuranceRate;
import com.eeit.hrms.payroll.service.InsuranceRateService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/payroll/rates")
public class InsuranceRateController {

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public String ratesPage() {
        boolean canAccess = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        return canAccess ? "payroll/rates" : "redirect:/payroll/my-pay";
    }
}

@RestController
@RequestMapping("/api/payroll/rates")
class InsuranceRateApiController {

    @Autowired
    private InsuranceRateService rateService;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public ResponseEntity<?> getAll() {
        boolean canRead = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        if (!canRead) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權檢視保險費率"));
        }
        return ResponseEntity.ok(rateService.getAllRates());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody InsuranceRate rate) {
        if (!currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權變更保險費率"));
        }
        try {
            InsuranceRate saved = rateService.saveRate(rate);
            return ResponseEntity.ok(Map.of("message", "保險費率儲存成功", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id) {
        if (!currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權刪除保險費率"));
        }
        try {
            rateService.deleteRate(id);
            return ResponseEntity.ok(Map.of("message", "費率已刪除"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}

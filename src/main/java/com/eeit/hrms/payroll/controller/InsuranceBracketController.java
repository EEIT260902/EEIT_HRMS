package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.common.dto.DataScope;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.payroll.entity.InsuranceBracket;
import com.eeit.hrms.payroll.service.InsuranceBracketService;
import com.eeit.hrms.payroll.service.InsuranceCalcService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

@Controller
@RequestMapping("/payroll/brackets")
public class InsuranceBracketController {

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public String bracketsPage() {
        boolean canAccess = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        return canAccess ? "payroll/brackets" : "redirect:/payroll/my-pay";
    }
}

@RestController
@RequestMapping("/api/payroll/brackets")
class InsuranceBracketApiController {

    @Autowired
    private InsuranceBracketService bracketService;

    @Autowired
    private InsuranceCalcService calcService;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping
    public ResponseEntity<?> getAll() {
        boolean canRead = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        if (!canRead) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權檢視投保級距"));
        }
        return ResponseEntity.ok(bracketService.getAllBrackets());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody InsuranceBracket bracket) {
        if (!currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權變更投保級距"));
        }
        try {
            InsuranceBracket saved = bracketService.saveBracket(bracket);
            return ResponseEntity.ok(Map.of("message", "保險級距儲存成功", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id) {
        if (!currentUserProvider.hasAuthority("SALARY_MANAGE")) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權刪除投保級距"));
        }
        try {
            bracketService.deleteBracket(id);
            return ResponseEntity.ok(Map.of("message", "級距已刪除"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // 驗收測試端點：GET /api/payroll/brackets/calc?salary=58400&dependents=0
    @GetMapping("/calc")
    public ResponseEntity<?> calculateBySalary(
            @RequestParam("salary") BigDecimal salary,
            @RequestParam(value = "dependents", defaultValue = "0") int dependents) {
        boolean canRead = currentUserProvider.hasAuthority("SALARY_MANAGE")
                || currentUserProvider.getDataScope("SALARY_READ") == DataScope.ALL;
        if (!canRead) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權執行保費級距試算"));
        }
        try {
            return ResponseEntity.ok(calcService.calculateInsuranceBySalary(salary, dependents));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}

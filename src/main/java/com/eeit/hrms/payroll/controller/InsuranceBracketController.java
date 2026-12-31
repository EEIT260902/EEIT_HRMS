package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.payroll.entity.InsuranceBracket;
import com.eeit.hrms.payroll.service.InsuranceBracketService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payroll/brackets")
public class InsuranceBracketController {

    @GetMapping
    public String bracketsPage() {
        return "payroll/brackets";
    }
}

@RestController
@RequestMapping("/api/payroll/brackets")
class InsuranceBracketApiController {

    @Autowired
    private InsuranceBracketService bracketService;

    @GetMapping
    public ResponseEntity<List<InsuranceBracket>> getAll() {
        return ResponseEntity.ok(bracketService.getAllBrackets());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody InsuranceBracket bracket) {
        try {
            InsuranceBracket saved = bracketService.saveBracket(bracket);
            return ResponseEntity.ok(Map.of("message", "保險級距儲存成功", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id) {
        try {
            bracketService.deleteBracket(id);
            return ResponseEntity.ok(Map.of("message", "級距已刪除"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
    
    //試算 API 端點
    @Autowired
    private com.eeit.hrms.payroll.service.InsuranceCalcService calcService;

    // 驗收測試端點：GET /api/payroll/brackets/calc?salary=58400&dependents=0
    @GetMapping("/calc")
    public ResponseEntity<?> calculateBySalary(
            @RequestParam("salary") java.math.BigDecimal salary,
            @RequestParam(value = "dependents", defaultValue = "0") int dependents) {
        try {
            return ResponseEntity.ok(calcService.calculateInsuranceBySalary(salary, dependents));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

}

package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.payroll.entity.InsuranceRate;
import com.eeit.hrms.payroll.service.InsuranceRateService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payroll/rates")
public class InsuranceRateController {

    @GetMapping
    public String ratesPage() {
        return "payroll/rates";
    }
}

@RestController
@RequestMapping("/api/payroll/rates")
class InsuranceRateApiController {

    @Autowired
    private InsuranceRateService rateService;

    @GetMapping
    public ResponseEntity<List<InsuranceRate>> getAll() {
        return ResponseEntity.ok(rateService.getAllRates());
    }

    @PostMapping
    public ResponseEntity<?> save(@Valid @RequestBody InsuranceRate rate) {
        try {
            InsuranceRate saved = rateService.saveRate(rate);
            return ResponseEntity.ok(Map.of("message", "保險費率儲存成功", "data", saved));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable("id") Long id) {
        try {
            rateService.deleteRate(id);
            return ResponseEntity.ok(Map.of("message", "費率已刪除"));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}

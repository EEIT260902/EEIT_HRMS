package com.eeit.hrms.payroll.controller;

import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.payroll.entity.PayrollPeriod;
import com.eeit.hrms.payroll.entity.Payslip;
import com.eeit.hrms.payroll.service.PayrollCalculationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/payroll")
public class PayrollExecutionController {

    @GetMapping("/simulation")
    public String simulationPage() {
        return "payroll/simulation";
    }

    @GetMapping("/periods")
    public String periodsPage() {
        return "payroll/periods";
    }

    @GetMapping("/payslips")
    public String payslipsPage() {
        return "payroll/payslips";
    }

    @GetMapping("/reports")
    public String reportsPage() {
        return "payroll/reports";
    }

    @GetMapping("/my-pay")
    public String myPayPage() {
        return "payroll/my-pay";
    }
}

@RestController
@RequestMapping("/api/payroll")
class PayrollExecutionApiController {

    @Autowired
    private PayrollCalculationService calcService;

    @Autowired
    private CurrentUserProvider currentUserProvider;

    @GetMapping("/periods")
    public List<PayrollPeriod> getPeriods() {
        return calcService.getAllPeriods();
    }

    @PostMapping("/periods")
    public ResponseEntity<?> createPeriod(@RequestBody PayrollPeriod period) {
        return ResponseEntity.ok(Map.of("message", "薪資週期已建立", "data", calcService.savePeriod(period)));
    }

    // [C-06 #62] 覆核鎖定薪資清冊（僅人事主管 HR_MANAGER 可操作）
    @PostMapping("/periods/{id}/finalize")
    public ResponseEntity<?> finalizePeriod(@PathVariable Long id) {
        boolean isHrManager = currentUserProvider.hasAuthority("HR_ANALYTICS_READ")
                || currentUserProvider.getCurrentPrincipal()
                        .map(p -> p.getRoleNames().stream().anyMatch(r -> r.contains("HR_MANAGER") || r.contains("人事主管")))
                        .orElse(false);

        if (!isHrManager) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：製表與覆核分離，僅人事主管 (HR_MANAGER) 可執行覆核鎖定！"));
        }
        try {
            return ResponseEntity.ok(Map.of("message", "已完成結算鎖定", "data", calcService.finalizePeriod(id)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // [C-07 #63] 正式發布電子薪資單
    @PostMapping("/periods/{id}/publish")
    public ResponseEntity<?> publishPeriod(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(Map.of("message", "已正式發布薪資單並連動首頁通知", "data", calcService.publishPeriod(id)));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/payslips")
    public List<Payslip> getPayslips() {
        return calcService.getAllPayslips();
    }

    @PostMapping("/simulate")
    public ResponseEntity<?> simulate(@RequestBody Map<String, Object> req) {
        try {
            Long empId = Long.valueOf(req.get("employeeId").toString());
            Long periodId = Long.valueOf(req.get("periodId").toString());
            BigDecimal base = new BigDecimal(req.get("baseAmount").toString());
            BigDecimal allowance = new BigDecimal(req.get("allowanceAmount").toString());
            BigDecimal deduction = new BigDecimal(req.get("deductionAmount").toString());

            Payslip slip = calcService.simulateAndSavePayslip(empId, periodId, base, allowance, deduction);
            return ResponseEntity.ok(Map.of("message", "試算完成並已建立薪資單草稿", "data", slip));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // [C-05 #61] 全員批次試算當月薪資
    @PostMapping("/batch-simulate/{periodId}")
    public ResponseEntity<?> batchSimulate(@PathVariable Long periodId) {
        try {
            List<Payslip> drafts = calcService.batchCalculateDraftPayslips(periodId);
            return ResponseEntity.ok(Map.of(
                "message", "已完成全員批次試算，共產出 " + drafts.size() + " 筆 DRAFT 薪資草稿！",
                "data", drafts
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // [C-08 #64] 開立薪資單修訂版 (v1 -> v2)
    @PostMapping("/payslips/{id}/revise")
    public ResponseEntity<?> revisePayslip(@PathVariable Long id) {
        try {
            Payslip revised = calcService.createPayslipRevision(id);
            return ResponseEntity.ok(Map.of(
                "message", "已開立修訂草稿 v" + revised.getRevisionNo() + "（原版本完整保留）",
                "data", revised
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // [C-09 #65] 員工依月份查詢本人已發布薪資單（管理員或猜他人 ID 一律回 403）
    @GetMapping("/my-payslips")
    public ResponseEntity<?> getMyPayslips(
            @RequestParam(required = false) Long targetEmpId,
            @RequestParam(required = false) String role) {

        boolean isSysAdmin = currentUserProvider.hasAuthority("ROLE_SYS_ADMIN")
                || currentUserProvider.getCurrentPrincipal()
                        .map(p -> p.getRoleNames().stream().anyMatch(r -> r.contains("SYS_ADMIN") || r.contains("系統管理員")))
                        .orElse(false);

        if (isSysAdmin || "SYS_ADMIN".equalsIgnoreCase(role) || "ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：系統管理員禁止存取員工個人薪資單！"));
        }

        Long currentEmpId = currentUserProvider.getCurrentEmployeeId();
        if (currentEmpId == null) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：當前帳號未綁定員工資料，無法查閱薪資單！"));
        }

        if (targetEmpId != null && !targetEmpId.equals(currentEmpId)) {
            return ResponseEntity.status(403).body(Map.of("message", "403 Forbidden：無權查閱其他員工之薪資單！"));
        }

        List<Payslip> myPublished = calcService.getAllPayslips().stream()
                .filter(s -> currentEmpId.equals(s.getEmployeeId()) && "PUBLISHED".equals(s.getStatus()))
                .toList();
        return ResponseEntity.ok(myPublished);
    }
}

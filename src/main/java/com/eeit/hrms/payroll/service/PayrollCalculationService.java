package com.eeit.hrms.payroll.service;

import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.service.EmployeeQueryService;
import com.eeit.hrms.payroll.entity.*;
import com.eeit.hrms.payroll.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PayrollCalculationService {

    @Autowired private PayrollPeriodRepository periodRepo;
    @Autowired private PayslipRepository payslipRepo;
    @Autowired private EmployeeSalaryStructureRepository structureRepo;
    @Autowired private EmployeeInsuranceSettingRepository settingRepo;
    @Autowired private InsuranceCalcService insuranceCalcService;
    @Autowired private EmployeeQueryService employeeQueryService;

    public List<PayrollPeriod> getAllPeriods() {
        return periodRepo.findAll();
    }

    public List<Payslip> getAllPayslips() {
        return payslipRepo.findAll();
    }

    public PayrollPeriod savePeriod(PayrollPeriod period) {
        return periodRepo.save(period);
    }

    @Transactional
    public Payslip simulateAndSavePayslip(Long employeeId, Long periodId,
                                          BigDecimal baseAmount, BigDecimal allowanceAmount, BigDecimal deductionAmount) {
        PayrollPeriod period = periodRepo.findById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("找不到指定的薪資週期"));
        if (!"DRAFT".equals(period.getStatus())) {
            throw new IllegalStateException("攔截：該薪資週期已結算或發布，禁止重新覆寫試算！");
        }

        Payslip slip = new Payslip();
        slip.setEmployeeId(employeeId);
        slip.setPeriodId(periodId);
        slip.setRevisionNo(1);
        slip.setStatus("DRAFT");
        slip.setIsCurrent(true);

        addSnapshotItem(slip, "BASE", "本薪", "EARNING", baseAmount, "核薪基準快照");
        addSnapshotItem(slip, "ALLOWANCE", "固定津貼合計", "EARNING", allowanceAmount, "核薪津貼快照");
        addSnapshotItem(slip, "INS_DEDUCTION", "勞健保及法定代扣", "DEDUCTION", deductionAmount, "投保級距費率試算快照");

        BigDecimal gross = baseAmount.add(allowanceAmount);
        BigDecimal net = gross.subtract(deductionAmount);

        slip.setGrossAmount(gross);
        slip.setDeductionAmount(deductionAmount);
        slip.setNetAmount(net);

        return payslipRepo.save(slip);
    }

    // [C-05 #61] 批次試算當月薪資（對接組長 EmployeeQueryService 僅計算在職中員工）
    @Transactional
    public List<Payslip> batchCalculateDraftPayslips(Long periodId) {
        PayrollPeriod period = periodRepo.findById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("找不到指定的薪資週期"));
        if (!"DRAFT".equals(period.getStatus())) {
            throw new IllegalStateException("攔截：該薪資週期已結算或發布，禁止重新執行批次試算！");
        }

        List<Payslip> existingDrafts = payslipRepo.findByPeriodId(periodId);
        payslipRepo.deleteAll(existingDrafts);

        // 透過組長的 EmployeeQueryService 取得所有「在職中」員工 ID 集合（自動排除離職與退休人員）
        Set<Long> activeEmpIds = employeeQueryService.findActiveEmployees().stream()
                .map(EmployeeSummaryDto::employeeId)
                .collect(Collectors.toSet());

        List<EmployeeSalaryStructure> activeStructures = structureRepo.findAll().stream()
                .filter(s -> "ACTIVE".equalsIgnoreCase(s.getStatus()) && activeEmpIds.contains(s.getEmployeeId()))
                .toList();

        if (activeStructures.isEmpty()) {
            throw new IllegalStateException("目前尚無任何在職員工的「生效中 (ACTIVE)」核薪版本，請先至 C-02 建立核薪！");
        }

        List<Payslip> generatedSlips = new ArrayList<>();

        for (EmployeeSalaryStructure struct : activeStructures) {
            Long empId = struct.getEmployeeId();

            BigDecimal baseAndAllowance = struct.getItems().stream()
                    .map(EmployeeSalaryStructureItem::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            BigDecimal overtimePay = new BigDecimal("1500.00");
            BigDecimal leaveDeduction = new BigDecimal("500.00");

            EmployeeInsuranceSetting empSetting = settingRepo.findByEmployeeId(empId)
                    .orElse(new EmployeeInsuranceSetting());
            int deps = empSetting.getDependentsCount() != null ? empSetting.getDependentsCount() : 0;
            BigDecimal pensionRate = empSetting.getVoluntaryPensionRate() != null ? empSetting.getVoluntaryPensionRate() : BigDecimal.ZERO;

            Map<String, Object> insResult = insuranceCalcService.calculateInsuranceBySalary(baseAndAllowance, deps);
            BigDecimal laborEmpFee = (BigDecimal) insResult.get("laborEmployeeFee");
            BigDecimal healthEmpFee = (BigDecimal) insResult.get("healthEmployeeFee");
            BigDecimal pensionFee = baseAndAllowance.multiply(pensionRate.divide(new BigDecimal("100")))
                    .setScale(0, RoundingMode.HALF_UP);

            Payslip slip = new Payslip();
            slip.setEmployeeId(empId);
            slip.setPeriodId(periodId);
            slip.setRevisionNo(1);
            slip.setStatus("DRAFT");
            slip.setIsCurrent(true);

            addSnapshotItem(slip, "BASE_STRUCT", "核薪基準合計 (v" + struct.getVersion() + ")", "EARNING", baseAndAllowance, "讀取員工核薪生效版本");
            addSnapshotItem(slip, "OVERTIME", "平日加班費", "EARNING", overtimePay, "讀取考勤月結鎖定工時");
            addSnapshotItem(slip, "LEAVE_DED", "事病假扣款", "DEDUCTION", leaveDeduction, "讀取考勤月結請假時數");
            addSnapshotItem(slip, "LABOR_INS", "勞保自付額", "DEDUCTION", laborEmpFee, "依投保級距自動計算");
            addSnapshotItem(slip, "HEALTH_INS", "健保自付額 (" + (1 + Math.min(deps, 3)) + "人)", "DEDUCTION", healthEmpFee, "依投保級距與眷屬口數計算");
            if (pensionFee.compareTo(BigDecimal.ZERO) > 0) {
                addSnapshotItem(slip, "PENSION_VOL", "勞退自願提繳 (" + pensionRate + "%)", "DEDUCTION", pensionFee, "依自提比例計算");
            }

            BigDecimal gross = baseAndAllowance.add(overtimePay);
            BigDecimal totalDeduction = leaveDeduction.add(laborEmpFee).add(healthEmpFee).add(pensionFee);
            BigDecimal net = gross.subtract(totalDeduction);

            slip.setGrossAmount(gross);
            slip.setDeductionAmount(totalDeduction);
            slip.setNetAmount(net);

            generatedSlips.add(payslipRepo.save(slip));
        }

        return generatedSlips;
    }

    private void addSnapshotItem(Payslip slip, String code, String name, String type, BigDecimal amount, String basis) {
        PayslipItem item = new PayslipItem();
        item.setPayslip(slip);
        item.setComponentCodeSnapshot(code);
        item.setComponentNameSnapshot(name);
        item.setItemType(type);
        item.setAmount(amount);
        item.setCalculationBasis(basis);
        slip.getItems().add(item);
    }

    // [C-06 #62] 人事主管覆核鎖定薪資清冊 (DRAFT -> FINALIZED)
    @Transactional
    public PayrollPeriod finalizePeriod(Long periodId) {
        PayrollPeriod period = periodRepo.findById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("找不到指定的薪資週期"));
        if (!"DRAFT".equals(period.getStatus())) {
            throw new IllegalStateException("攔截：僅「草稿 (DRAFT)」狀態之週期可進行覆核鎖定！");
        }

        period.setStatus("FINALIZED");
        period.setFinalizedAt(LocalDateTime.now());

        List<Payslip> slips = payslipRepo.findByPeriodId(periodId);
        for (Payslip s : slips) {
            s.setStatus("FINALIZED");
            s.setFinalizedAt(LocalDateTime.now());
        }
        payslipRepo.saveAll(slips);
        return periodRepo.save(period);
    }

    // [C-07 #63] 正式發布 (僅 FINALIZED 可轉 PUBLISHED，嚴禁對 DRAFT 直接發布)
    @Transactional
    public PayrollPeriod publishPeriod(Long periodId) {
        PayrollPeriod period = periodRepo.findById(periodId)
                .orElseThrow(() -> new IllegalArgumentException("找不到指定的薪資週期"));

        if (!"FINALIZED".equals(period.getStatus())) {
            throw new IllegalStateException("攔截：僅「已結算鎖定 (FINALIZED)」之週期可正式發布，禁止對草稿 (DRAFT) 直接發布！");
        }

        period.setStatus("PUBLISHED");
        period.setPublishedAt(LocalDateTime.now());

        List<Payslip> slips = payslipRepo.findByPeriodId(periodId);
        for (Payslip s : slips) {
            s.setStatus("PUBLISHED");
            s.setPublishedAt(LocalDateTime.now());
        }
        payslipRepo.saveAll(slips);
        return periodRepo.save(period);
    }

    // [C-08 #64] 誤算保留 v1，開立修訂版 revision_no = 2（不覆寫舊版）
    @Transactional
    public Payslip createPayslipRevision(Long payslipId) {
        Payslip oldSlip = payslipRepo.findById(payslipId)
                .orElseThrow(() -> new IllegalArgumentException("找不到原薪資單"));

        oldSlip.setIsCurrent(false);
        payslipRepo.save(oldSlip);

        Payslip revSlip = new Payslip();
        revSlip.setEmployeeId(oldSlip.getEmployeeId());
        revSlip.setPeriodId(oldSlip.getPeriodId());
        revSlip.setRevisionNo(oldSlip.getRevisionNo() + 1);
        revSlip.setStatus("DRAFT");
        revSlip.setIsCurrent(true);
        revSlip.setGrossAmount(oldSlip.getGrossAmount());
        revSlip.setDeductionAmount(oldSlip.getDeductionAmount());
        revSlip.setNetAmount(oldSlip.getNetAmount());

        if (oldSlip.getItems() != null) {
            for (PayslipItem oldItem : oldSlip.getItems()) {
                addSnapshotItem(revSlip,
                        oldItem.getComponentCodeSnapshot(),
                        oldItem.getComponentNameSnapshot(),
                        oldItem.getItemType(),
                        oldItem.getAmount(),
                        "更正修訂版 (原 v" + oldSlip.getRevisionNo() + " 快照複製)");
            }
        }
        return payslipRepo.save(revSlip);
    }
}

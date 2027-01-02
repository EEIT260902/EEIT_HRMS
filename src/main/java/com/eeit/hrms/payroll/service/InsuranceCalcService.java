package com.eeit.hrms.payroll.service;

import com.eeit.hrms.payroll.entity.InsuranceBracket;
import com.eeit.hrms.payroll.entity.InsuranceRate;
import com.eeit.hrms.payroll.repository.InsuranceBracketRepository;
import com.eeit.hrms.payroll.repository.InsuranceRateRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class InsuranceCalcService {

    @Autowired
    private InsuranceBracketRepository bracketRepo;

    @Autowired
    private InsuranceRateRepository rateRepo;

    /**
     * 依輸入月薪自動查詢勞健保級距，並計算員工自付額與雇主負擔金額
     */
    public Map<String, Object> calculateInsuranceBySalary(BigDecimal monthlySalary, int dependentsCount) {
        if (monthlySalary == null || monthlySalary.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("月薪不可為負數！");
        }

        // 1. 查詢勞保級距與費率
        InsuranceBracket laborBracket = bracketRepo
                .findFirstByInsuranceTypeAndWageFromLessThanEqualAndWageToGreaterThanEqualOrderByEffectiveFromDesc(
                        "LABOR", monthlySalary, monthlySalary)
                .orElseThrow(() -> new IllegalStateException("找不到對應的勞保投保級距！"));

        InsuranceRate laborRate = rateRepo.findFirstByInsuranceTypeOrderByEffectiveFromDesc("LABOR")
                .orElseThrow(() -> new IllegalStateException("找不到勞保費率設定！"));

        // 勞保員工自付 = 投保額 * 總費率 * 員工負擔比例
        BigDecimal laborEmployeeFee = laborBracket.getInsuredAmount()
                .multiply(laborRate.getRate())
                .multiply(laborRate.getEmployeeRatio())
                .setScale(0, RoundingMode.HALF_UP);

        // 勞保雇主負擔 = 投保額 * 總費率 * 雇主負擔比例
        BigDecimal laborEmployerFee = laborBracket.getInsuredAmount()
                .multiply(laborRate.getRate())
                .multiply(laborRate.getEmployerRatio())
                .setScale(0, RoundingMode.HALF_UP);

        // 2. 查詢健保級距與費率
        InsuranceBracket healthBracket = bracketRepo
                .findFirstByInsuranceTypeAndWageFromLessThanEqualAndWageToGreaterThanEqualOrderByEffectiveFromDesc(
                        "HEALTH", monthlySalary, monthlySalary)
                .orElseThrow(() -> new IllegalStateException("找不到對應的健保投保級距！"));

        InsuranceRate healthRate = rateRepo.findFirstByInsuranceTypeOrderByEffectiveFromDesc("HEALTH")
                .orElseThrow(() -> new IllegalStateException("找不到健保費率設定！"));

        // 健保眷屬計費上限 3 口
        int billableDeps = Math.min(Math.max(dependentsCount, 0), 3);
        BigDecimal headCount = BigDecimal.valueOf(1 + billableDeps);

        // 健保員工自付 = 投保額 * 總費率 * 員工負擔比例 * (1本人 + 眷屬口數)
        BigDecimal healthEmployeeFee = healthBracket.getInsuredAmount()
                .multiply(healthRate.getRate())
                .multiply(healthRate.getEmployeeRatio())
                .multiply(headCount)
                .setScale(0, RoundingMode.HALF_UP);

        // 健保雇主負擔 = 投保額 * 總費率 * 雇主負擔比例 * (1 + 平均眷口數 0.56)
        BigDecimal healthEmployerFee = healthBracket.getInsuredAmount()
                .multiply(healthRate.getRate())
                .multiply(healthRate.getEmployerRatio())
                .multiply(new BigDecimal("1.56"))
                .setScale(0, RoundingMode.HALF_UP);

        // 3. 彙整回傳結果
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("monthlySalary", monthlySalary);
        result.put("laborInsuredAmount", laborBracket.getInsuredAmount());
        result.put("laborEmployeeFee", laborEmployeeFee);
        result.put("laborEmployerFee", laborEmployerFee);
        result.put("healthInsuredAmount", healthBracket.getInsuredAmount());
        result.put("healthEmployeeFee", healthEmployeeFee);
        result.put("healthEmployerFee", healthEmployerFee);
        result.put("totalEmployeeDeduction", laborEmployeeFee.add(healthEmployeeFee));
        result.put("totalEmployerContribution", laborEmployerFee.add(healthEmployerFee));
        return result;
    }
}

package com.eeit.hrms.payroll.repository;

import com.eeit.hrms.payroll.entity.InsuranceBracket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.math.BigDecimal;
import java.util.Optional;

public interface InsuranceBracketRepository extends JpaRepository<InsuranceBracket, Long> {
    // 自動依月薪查詢對應的投保級距 (wage_from <= 月薪 <= wage_to)
    Optional<InsuranceBracket> findFirstByInsuranceTypeAndWageFromLessThanEqualAndWageToGreaterThanEqualOrderByEffectiveFromDesc(
            String insuranceType, BigDecimal salary1, BigDecimal salary2);
}

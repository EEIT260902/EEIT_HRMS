package com.eeit.hrms.payroll.repository;
import com.eeit.hrms.payroll.entity.Payslip;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface PayslipRepository extends JpaRepository<Payslip, Long> {
    List<Payslip> findByPeriodId(Long periodId);
    List<Payslip> findByEmployeeIdAndStatusOrderByPayslipIdDesc(Long employeeId, String status);
}

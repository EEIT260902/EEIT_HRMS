package com.eeit.hrms.payroll.service;

import com.eeit.hrms.common.dto.NotificationItemDto;
import com.eeit.hrms.common.security.CurrentUserPrincipal;
import com.eeit.hrms.common.service.NotificationCenterProvider;
import com.eeit.hrms.payroll.entity.Payslip;
import com.eeit.hrms.payroll.repository.PayslipRepository;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PayrollNotificationProvider implements NotificationCenterProvider {

    private final PayslipRepository payslipRepo;

    public PayrollNotificationProvider(PayslipRepository payslipRepo) {
        this.payslipRepo = payslipRepo;
    }

    @Override
    public List<NotificationItemDto> provideNotifications(CurrentUserPrincipal principal) {
        // 系統管理員或未綁定員工帳號不顯示薪資通知
        if (principal == null || principal.getEmployeeId() == null) {
            return List.of();
        }

        Long empId = principal.getEmployeeId();
        List<NotificationItemDto> notifications = new ArrayList<>();

        // 查詢該員工「已正式發布 (PUBLISHED)」且為現行版本的薪資單
        List<Payslip> publishedSlips = payslipRepo.findAll().stream()
                .filter(s -> empId.equals(s.getEmployeeId())
                        && "PUBLISHED".equals(s.getStatus())
                        && Boolean.TRUE.equals(s.getIsCurrent()))
                .toList();

        for (Payslip slip : publishedSlips) {
            notifications.add(new NotificationItemDto(
                    "payroll-published-" + slip.getPayslipId(),
                    "電子薪資單",
                    "薪資週期 #" + slip.getPeriodId() + " 電子薪資單已發布",
                    "實發淨額 NT$ " + slip.getNetAmount().toPlainString() + "，點擊前往查閱明細。",
                    "/payroll/my-pay",
                    "success",
                    "bi-cash-coin"
            ));
        }

        return notifications;
    }
}

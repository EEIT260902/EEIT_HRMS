package com.eeit.hrms.employee.service;

import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.employee.dto.EmployeeSaveRequest;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.OnboardingOfferCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class EmployeeOnboardingServiceImpl implements EmployeeOnboardingService {

    private final EmployeeService employeeService;

    public EmployeeOnboardingServiceImpl(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @Override
    @Transactional
    public Long createFromOffer(OnboardingOfferCommand command) {
        if (command == null) {
            throw new BusinessException("報到入職參數不可為空");
        }
        if (command.fullName() == null || command.fullName().isBlank()) {
            throw new BusinessException("報到員工姓名不可為空");
        }
        if (command.email() == null || command.email().isBlank()) {
            throw new BusinessException("報到員工電子郵件不可為空");
        }
        if (command.departmentId() == null || command.positionId() == null) {
            throw new BusinessException("報到員工必須指定部門與職位");
        }

        String empNo = (command.employeeNo() != null && !command.employeeNo().isBlank())
                ? command.employeeNo().trim().toUpperCase()
                : employeeService.generateTimestampEmployeeNo(command.departmentId());

        String status = (command.employmentStatus() != null && !command.employmentStatus().isBlank())
                ? command.employmentStatus().trim().toUpperCase()
                : "PROBATION";

        String username = (command.username() != null && !command.username().isBlank())
                ? command.username().trim()
                : empNo.toLowerCase();

        String initialPwd = (command.rawInitialPassword() != null && !command.rawInitialPassword().isBlank())
                ? command.rawInitialPassword().trim()
                : "Password@123";

        EmployeeSaveRequest saveReq = new EmployeeSaveRequest(
                empNo,
                command.fullName().trim(),
                command.email().trim(),
                command.phone(),
                command.departmentId(),
                command.positionId(),
                command.managerId(),
                command.hireDate() != null ? command.hireDate() : LocalDate.now(),
                command.cardUid(),
                status,
                null,
                null,
                null,
                "HIRE",
                command.hireDate() != null ? command.hireDate() : LocalDate.now(),
                "招募錄取確認報到轉入員工主檔",
                true,
                username,
                initialPwd
        );

        EmployeeSummaryDto created = employeeService.createEmployee(saveReq);
        return created.employeeId();
    }
}

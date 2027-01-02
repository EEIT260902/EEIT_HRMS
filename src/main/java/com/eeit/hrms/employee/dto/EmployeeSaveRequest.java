package com.eeit.hrms.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EmployeeSaveRequest(
        @Size(max = 30, message = "員工編號不可超過 30 字元")
        @Pattern(regexp = "^\\s*\\d*\\s*$", message = "員工編號僅限純數字格式")
        String employeeNo,

        @NotBlank(message = "員工姓名不可為空")
        @Size(max = 100, message = "員工姓名不可超過 100 字元")
        String fullName,

        @Size(max = 10, message = "性別代碼格式不正確")
        String gender,

        @NotBlank(message = "Email 不可為空")
        @Email(message = "Email 格式不正確")
        @Size(max = 254, message = "Email 長度不可超過 254 字元")
        String email,

        @Size(max = 30, message = "聯絡電話不可超過 30 字元")
        String phone,

        @NotNull(message = "請選擇所屬部門")
        Long departmentId,

        @NotNull(message = "請選擇職位")
        Long positionId,

        Long managerId,

        @NotNull(message = "到職日不可為空")
        LocalDate hireDate,

        @Size(max = 50, message = "門禁卡號不可超過 50 字元")
        String cardUid,

        @NotBlank(message = "在職狀態不可為空")
        String employmentStatus,

        @Size(max = 100, message = "緊急聯絡人姓名不可超過 100 字元")
        String emergencyContactName,

        @Size(max = 30, message = "緊急聯絡人關係不可超過 30 字元")
        String emergencyContactRelation,

        @Size(max = 30, message = "緊急聯絡人電話不可超過 30 字元")
        String emergencyContactPhone,

        String changeType,
        LocalDate effectiveDate,
        @Size(max = 500, message = "異動原因不可超過 500 字元")
        String changeReason,

        Boolean createAccount,
        @Size(max = 50, message = "初始帳號不可超過 50 字元")
        String initialUsername,
        @Size(max = 100, message = "初始密碼不可超過 100 字元")
        String initialPassword
) {
    public EmployeeSaveRequest(
            String employeeNo,
            String fullName,
            String email,
            String phone,
            Long departmentId,
            Long positionId,
            Long managerId,
            LocalDate hireDate,
            String cardUid,
            String employmentStatus,
            String emergencyContactName,
            String emergencyContactRelation,
            String emergencyContactPhone,
            String changeType,
            LocalDate effectiveDate,
            String changeReason,
            Boolean createAccount,
            String initialUsername,
            String initialPassword
    ) {
        this(employeeNo, fullName, null, email, phone, departmentId, positionId, managerId,
                hireDate, cardUid, employmentStatus, emergencyContactName, emergencyContactRelation,
                emergencyContactPhone, changeType, effectiveDate, changeReason,
                createAccount, initialUsername, initialPassword);
    }
}

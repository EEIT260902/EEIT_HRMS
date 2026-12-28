package com.eeit.hrms.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * 人資專用員工建檔／異動請求 DTO。
 */
public record EmployeeSaveRequest(
        @Size(max = 30, message = "員工編號不可超過 30 字元")
        String employeeNo,

        @NotBlank(message = "員工姓名不可為空")
        @Size(max = 100, message = "員工姓名不可超過 100 字元")
        String fullName,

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

        /** 職務調動時之異動類型 (TRANSFER / PROMOTION / MANAGER_CHANGE) 與生效日、原因 */
        String changeType,
        LocalDate effectiveDate,
        @Size(max = 500, message = "異動原因不可超過 500 字元")
        String changeReason,

        /** 新增員工時可選同步開通系統帳號 */
        Boolean createAccount,
        @Size(max = 50, message = "初始帳號不可超過 50 字元")
        String initialUsername,
        @Size(max = 100, message = "初始密碼不可超過 100 字元")
        String initialPassword
) {
}

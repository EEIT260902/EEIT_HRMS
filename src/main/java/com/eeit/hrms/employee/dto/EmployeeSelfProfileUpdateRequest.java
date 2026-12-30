package com.eeit.hrms.employee.dto;

import jakarta.validation.constraints.Size;

public record EmployeeSelfProfileUpdateRequest(
        @Size(max = 30, message = "聯絡電話不可超過 30 字元")
        String phone,

        @Size(max = 100, message = "緊急聯絡人姓名不可超過 100 字元")
        String emergencyContactName,

        @Size(max = 30, message = "緊急聯絡人關係不可超過 30 字元")
        String emergencyContactRelation,

        @Size(max = 30, message = "緊急聯絡人電話不可超過 30 字元")
        String emergencyContactPhone
) {
}

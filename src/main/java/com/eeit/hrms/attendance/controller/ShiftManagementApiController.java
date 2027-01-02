package com.eeit.hrms.attendance.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.eeit.hrms.attendance.dto.EmployeeOptionDto;
import com.eeit.hrms.attendance.dto.ShiftAssignmentDto;
import com.eeit.hrms.attendance.dto.ShiftAssignmentRequest;
import com.eeit.hrms.attendance.dto.ShiftAssignmentPeriodRequest;
import com.eeit.hrms.attendance.dto.ShiftDto;
import com.eeit.hrms.attendance.dto.ShiftSaveRequest;
import com.eeit.hrms.attendance.service.ShiftManagementService;
import com.eeit.hrms.common.dto.ApiResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance/shifts")
@PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
public class ShiftManagementApiController {
    private final ShiftManagementService service;
    public ShiftManagementApiController(ShiftManagementService service) { this.service = service; }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ShiftDto>>> getShifts() {
        return ResponseEntity.ok(ApiResponse.ok(service.getShifts()));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ShiftDto>> createShift(@Valid @RequestBody ShiftSaveRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("班別新增成功", service.createShift(request)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<ShiftDto>> setShiftStatus(@PathVariable Long id, @RequestParam boolean active) {
        return ResponseEntity.ok(ApiResponse.ok(active ? "班別已啟用" : "班別已停用", service.setShiftActive(id, active)));
    }

    @GetMapping("/employees")
    public ResponseEntity<ApiResponse<List<EmployeeOptionDto>>> getEmployees() {
        return ResponseEntity.ok(ApiResponse.ok(service.getEmployees()));
    }

    @GetMapping("/assignments")
    public ResponseEntity<ApiResponse<List<ShiftAssignmentDto>>> getAssignments() {
        return ResponseEntity.ok(ApiResponse.ok(service.getAssignments()));
    }

    @PostMapping("/assignments")
    public ResponseEntity<ApiResponse<ShiftAssignmentDto>> createAssignment(@Valid @RequestBody ShiftAssignmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("員工班別指派成功", service.createAssignment(request)));
    }

    @PatchMapping("/assignments/{id}/period")
    public ResponseEntity<ApiResponse<ShiftAssignmentDto>> updateAssignmentPeriod(
            @PathVariable Long id, @Valid @RequestBody ShiftAssignmentPeriodRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("班別指派期間已更新",
                service.updateAssignmentPeriod(id, request.getEffectiveFrom(), request.getEffectiveTo())));
    }

    @PatchMapping("/assignments/{id}/end-date")
    public ResponseEntity<ApiResponse<ShiftAssignmentDto>> updateAssignmentEndDate(
            @PathVariable Long id, @RequestParam(required = false) LocalDate effectiveTo) {
        return ResponseEntity.ok(ApiResponse.ok("班別指派期間已更新", service.updateAssignmentEndDate(id, effectiveTo)));
    }
}

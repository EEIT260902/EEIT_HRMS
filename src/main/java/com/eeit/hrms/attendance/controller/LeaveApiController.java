package com.eeit.hrms.attendance.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.eeit.hrms.attendance.dto.ApprovalDecisionRequest;
import com.eeit.hrms.attendance.dto.EmployeeOptionDto;
import com.eeit.hrms.attendance.dto.LeaveBalanceAllocationRequest;
import com.eeit.hrms.attendance.dto.LeaveBalanceAllocationResultDto;
import com.eeit.hrms.attendance.dto.LeaveBalanceManagementDto;
import com.eeit.hrms.attendance.dto.LeaveApplyRequest;
import com.eeit.hrms.attendance.dto.LeaveBalanceDto;
import com.eeit.hrms.attendance.dto.LeaveCalculationDto;
import com.eeit.hrms.attendance.dto.LeaveRequestDto;
import com.eeit.hrms.attendance.dto.LeaveTypeSaveRequest;
import com.eeit.hrms.attendance.entity.LeaveType;
import com.eeit.hrms.attendance.service.LeaveService;
import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserProvider;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance/leaves")
public class LeaveApiController {

    private final LeaveService leaveService;
    private final CurrentUserProvider currentUserProvider;

    public LeaveApiController(
            LeaveService leaveService,
            CurrentUserProvider currentUserProvider) {
        this.leaveService = leaveService;
        this.currentUserProvider = currentUserProvider;
    }

    private Long requireCurrentEmployeeId() {
        Long employeeId = currentUserProvider.getCurrentEmployeeId();
        if (employeeId == null) {
            throw new BusinessException("目前登入帳號未綁定員工資料");
        }
        return employeeId;
    }

    /**
     * 取得所有啟用中的假別清單
     */
    @GetMapping("/types")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<List<LeaveType>>> getActiveLeaveTypes() {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getActiveLeaveTypes()));
    }

    /** [B-01] 管理端假別清單（包含停用項目）。 */
    @GetMapping("/types/manage")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<List<LeaveType>>> getAllLeaveTypes() {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getAllLeaveTypes()));
    }

    /** [B-01] 新增假別。 */
    @PostMapping("/types")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<LeaveType>> createLeaveType(
            @Valid @RequestBody LeaveTypeSaveRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("假別新增成功", leaveService.createLeaveType(request)));
    }

    /** [B-01] 修改假別。 */
    @PutMapping("/types/{id}")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<LeaveType>> updateLeaveType(
            @PathVariable Long id, @Valid @RequestBody LeaveTypeSaveRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("假別更新成功", leaveService.updateLeaveType(id, request)));
    }

    /** [B-01] 啟用／停用假別。 */
    @PatchMapping("/types/{id}/status")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<LeaveType>> setLeaveTypeStatus(
            @PathVariable Long id, @RequestParam boolean active) {
        String message = active ? "假別已啟用" : "假別已停用";
        return ResponseEntity.ok(ApiResponse.ok(message, leaveService.setLeaveTypeActive(id, active)));
    }

    /**
     * [B-08] 查詢個人剩餘假別額度
     */
    @GetMapping("/balances")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<List<LeaveBalanceDto>>> getMyBalances(
            @RequestParam(name = "year", required = false) Integer year) {
        Long empId = requireCurrentEmployeeId();
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getPersonalBalances(empId, year)));
    }

    /** [B-02] 管理端員工選單。 */
    @GetMapping("/balances/manage/employees")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<List<EmployeeOptionDto>>> getAllocationEmployees() {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getAllocationEmployees()));
    }

    /** [B-02] 管理端額度列表。 */
    @GetMapping("/balances/manage")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<List<LeaveBalanceManagementDto>>> getManagedBalances(
            @RequestParam Long leaveTypeId, @RequestParam Short year) {
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getManagedBalances(leaveTypeId, year)));
    }

    /** [B-02] 批次配發年度假別額度。 */
    @PostMapping("/balances/allocate")
    @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
    public ResponseEntity<ApiResponse<LeaveBalanceAllocationResultDto>> allocateBalances(
            @Valid @RequestBody LeaveBalanceAllocationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok("員工假別額度配發完成", leaveService.allocateBalances(request)));
    }

    /**
     * [B-09] 請假時數自動試算 API
     */
    @GetMapping("/calculate")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<LeaveCalculationDto>> calculateLeave(
            @RequestParam("startAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startAt,
            @RequestParam("endAt") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endAt) {
        Long empId = requireCurrentEmployeeId();
        return ResponseEntity.ok(ApiResponse.ok(leaveService.calculateLeaveMinutes(empId, startAt, endAt)));
    }

    /**
     * [B-09] 送出請假申請
     */
    @PostMapping
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> applyLeave(@Valid @RequestBody LeaveApplyRequest request) {
        Long empId = requireCurrentEmployeeId();
        LeaveRequestDto created = leaveService.applyLeave(empId, request);
        return ResponseEntity.ok(ApiResponse.ok("請假申請已送出，等待直屬主管審核", created));
    }

    /**
     * 查詢個人請假紀錄列表
     */
    @GetMapping("/my")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<List<LeaveRequestDto>>> getMyLeaves() {
        Long empId = requireCurrentEmployeeId();
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getMyLeaveRequests(empId)));
    }

    /**
     * [B-10] 撤銷待審請假單
     */
    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> cancelLeave(@PathVariable("id") Long id) {
        Long empId = requireCurrentEmployeeId();
        LeaveRequestDto updated = leaveService.cancelLeave(empId, id);
        return ResponseEntity.ok(ApiResponse.ok("已成功撤銷請假申請", updated));
    }

    /**
     * [B-12 / B-13] 查詢主管待審核部屬假單
     */
    @GetMapping("/pending-approvals")
    @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public ResponseEntity<ApiResponse<List<LeaveRequestDto>>> getPendingApprovals() {
        Long managerId = requireCurrentEmployeeId();
        return ResponseEntity.ok(ApiResponse.ok(leaveService.getPendingApprovalsForManager(managerId)));
    }

    /**
     * [B-12] 主管核准請假申請
     */
    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> approveLeave(
            @PathVariable("id") Long id,
            @RequestBody(required = false) ApprovalDecisionRequest request) {
        Long managerId = requireCurrentEmployeeId();
        String note = request != null ? request.getDecisionNote() : null;
        LeaveRequestDto updated = leaveService.decideLeave(managerId, id, true, note);
        return ResponseEntity.ok(ApiResponse.ok("已核准該筆請假申請", updated));
    }

    /**
     * [B-13] 主管駁回請假申請
     */
    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public ResponseEntity<ApiResponse<LeaveRequestDto>> rejectLeave(
            @PathVariable("id") Long id,
            @Valid @RequestBody ApprovalDecisionRequest request) {
        Long managerId = requireCurrentEmployeeId();
        LeaveRequestDto updated = leaveService.decideLeave(managerId, id, false, request.getDecisionNote());
        return ResponseEntity.ok(ApiResponse.ok("已駁回該筆請假申請", updated));
    }
}

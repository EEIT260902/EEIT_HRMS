package com.eeit.hrms.attendance.controller;

import java.util.List;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.eeit.hrms.attendance.dto.OvertimeApplyRequest;
import com.eeit.hrms.attendance.dto.OvertimeDecisionRequest;
import com.eeit.hrms.attendance.dto.OvertimeRequestDto;
import com.eeit.hrms.attendance.service.OvertimeService;
import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance/overtime")
public class OvertimeApiController {
    private final OvertimeService service; private final CurrentUserProvider currentUser;
    public OvertimeApiController(OvertimeService service, CurrentUserProvider currentUser){this.service=service;this.currentUser=currentUser;}
    private Long employee(){Long id=currentUser.getCurrentEmployeeId();if(id==null)throw new BusinessException("目前登入帳號未綁定員工資料");return id;}
    @GetMapping("/monthly-usage") @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<Map<String,Object>>> monthlyUsage(@RequestParam(required=false) String month){YearMonth ym=null;if(month!=null&&!month.isBlank())try{ym=YearMonth.parse(month);}catch(DateTimeParseException e){throw new BusinessException("月份格式錯誤，請使用 YYYY-MM");}return ResponseEntity.ok(ApiResponse.ok(service.monthlyUsage(employee(),ym)));}
    @GetMapping("/my") @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<List<OvertimeRequestDto>>> mine(){return ResponseEntity.ok(ApiResponse.ok(service.mine(employee())));}
    @PostMapping @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<OvertimeRequestDto>> submit(@Valid @RequestBody OvertimeApplyRequest request){return ResponseEntity.ok(ApiResponse.ok("加班申請已送出",service.submit(employee(),request)));}
    @PatchMapping("/{id}/cancel") @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<OvertimeRequestDto>> cancel(@PathVariable Long id){return ResponseEntity.ok(ApiResponse.ok("加班申請已撤銷",service.cancel(employee(),id)));}
    @GetMapping("/pending-approvals") @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public ResponseEntity<ApiResponse<List<OvertimeRequestDto>>> pending(){return ResponseEntity.ok(ApiResponse.ok(service.pending(employee())));}
    @PatchMapping("/{id}/approve") @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public ResponseEntity<ApiResponse<OvertimeRequestDto>> approve(@PathVariable Long id,@RequestBody(required=false) OvertimeDecisionRequest req){return ResponseEntity.ok(ApiResponse.ok("加班申請已核准",service.decide(employee(),id,true,req==null?null:req.getDecisionNote())));}
    @PatchMapping("/{id}/reject") @PreAuthorize("hasAuthority('LEAVE_APPROVE')")
    public ResponseEntity<ApiResponse<OvertimeRequestDto>> reject(@PathVariable Long id,@Valid @RequestBody OvertimeDecisionRequest req){return ResponseEntity.ok(ApiResponse.ok("加班申請已駁回",service.decide(employee(),id,false,req.getDecisionNote())));}
}

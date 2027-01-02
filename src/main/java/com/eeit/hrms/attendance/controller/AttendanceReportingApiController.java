package com.eeit.hrms.attendance.controller;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.eeit.hrms.attendance.service.AttendanceReportingService;
import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserProvider;
@RestController @RequestMapping("/api/attendance/reports")
public class AttendanceReportingApiController {
 private final AttendanceReportingService service; private final CurrentUserProvider current;
 public AttendanceReportingApiController(AttendanceReportingService s,CurrentUserProvider c){service=s;current=c;}
 private YearMonth month(String value){try{return value==null||value.isBlank()?YearMonth.now(ZoneId.of("Asia/Taipei")):YearMonth.parse(value);}catch(DateTimeParseException e){throw new BusinessException("月份格式錯誤，請使用 YYYY-MM");}}
 @GetMapping("/leave-statistics") @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
 public ResponseEntity<ApiResponse<List<Map<String,Object>>>> leaveStatistics(@RequestParam(required=false) String month){return ResponseEntity.ok(ApiResponse.ok(service.leaveStatistics(month(month))));}
 @PostMapping("/settlement") @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
 public ResponseEntity<ApiResponse<Map<String,Object>>> settle(@RequestParam String month){Long user=current.getCurrentUserId();if(user==null)throw new BusinessException("無法取得登入帳號");return ResponseEntity.ok(ApiResponse.ok("考勤月結已完成",service.settle(month(month),user)));}
 @GetMapping("/settlement") @PreAuthorize("hasAuthority('ATTENDANCE_MANAGE')")
 public ResponseEntity<ApiResponse<List<Map<String,Object>>>> currentSummaries(@RequestParam String month){return ResponseEntity.ok(ApiResponse.ok(service.currentSummaries(month(month))));}
}

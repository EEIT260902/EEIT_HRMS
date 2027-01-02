package com.eeit.hrms.attendance.controller;

import java.time.YearMonth;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.nio.charset.StandardCharsets;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.eeit.hrms.attendance.dto.AttendanceRecordDto;
import com.eeit.hrms.attendance.dto.PunchRequest;
import com.eeit.hrms.attendance.dto.TodayAttendanceStatusDto;
import com.eeit.hrms.attendance.service.AttendanceService;
import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceApiController {

    private final AttendanceService attendanceService;
    private final CurrentUserProvider currentUserProvider;

    public AttendanceApiController(
            AttendanceService attendanceService,
            CurrentUserProvider currentUserProvider) {
        this.attendanceService = attendanceService;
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
     * [B-05] 網頁上班/下班打卡 API
     */
    @PostMapping("/punch")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<AttendanceRecordDto>> punch(@Valid @RequestBody PunchRequest request) {
        Long employeeId = requireCurrentEmployeeId();
        AttendanceRecordDto result = attendanceService.punchWeb(employeeId, request);
        String msg = "IN".equalsIgnoreCase(request.getPunchType()) ? "上班打卡成功" : "下班打卡成功";
        return ResponseEntity.ok(ApiResponse.ok(msg, result));
    }

    /**
     * 取得登入者今日打卡狀態
     */
    @GetMapping("/today")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<TodayAttendanceStatusDto>> getTodayStatus() {
        Long employeeId = requireCurrentEmployeeId();
        return ResponseEntity.ok(ApiResponse.ok(attendanceService.getTodayStatus(employeeId)));
    }

    /**
     * [B-06] 查詢個人出勤紀錄 API (month 格式: YYYY-MM，預設當月)
     */
    @GetMapping("/my-records")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<ApiResponse<List<AttendanceRecordDto>>> getMyRecords(
            @RequestParam(name = "month", required = false) String month,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate) {
        Long employeeId = requireCurrentEmployeeId();
        List<AttendanceRecordDto> result;
        if ((startDate == null) != (endDate == null)) throw new BusinessException("起始與結束日期必須同時提供");
        if (startDate != null) {
            try { result=attendanceService.getPersonalRecords(employeeId,LocalDate.parse(startDate),LocalDate.parse(endDate)); }
            catch (DateTimeParseException ex) { throw new BusinessException("日期格式錯誤，請使用 YYYY-MM-DD"); }
        } else {
            YearMonth ym=null;
            if(month!=null&&!month.isBlank()) try { ym=YearMonth.parse(month.trim()); }
            catch(DateTimeParseException ex){throw new BusinessException("月份格式錯誤，請使用 YYYY-MM");}
            result=attendanceService.getPersonalRecords(employeeId,ym);
        }
        return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @GetMapping(value="/my-records/export", produces="text/csv;charset=UTF-8")
    @PreAuthorize("hasAuthority('ATTENDANCE_READ')")
    public ResponseEntity<byte[]> exportMyRecords(@RequestParam(name="month",required=false) String month) {
        Long employeeId=requireCurrentEmployeeId(); YearMonth ym=null;
        if(month!=null&&!month.isBlank()) try {ym=YearMonth.parse(month.trim());}
        catch(DateTimeParseException ex){throw new BusinessException("月份格式錯誤，請使用 YYYY-MM");}
        List<AttendanceRecordDto> rows=attendanceService.getPersonalRecords(employeeId,ym);
        StringBuilder csv=new StringBuilder("\uFEFF工作日期,班別,上班時間,下班時間,上班方式,下班方式,上班地點,下班地點,工時分鐘,狀態,備註\r\n");
        for(AttendanceRecordDto r:rows){csv.append(csv(r.getWorkDate()==null?"":r.getWorkDate().toString())).append(',')
            .append(csv(r.getShiftName())).append(',').append(csv(r.getClockInTime())).append(',').append(csv(r.getClockOutTime())).append(',')
            .append(csv(r.getClockInMethod())).append(',').append(csv(r.getClockOutMethod())).append(',').append(csv(r.getClockInLocation())).append(',')
            .append(csv(r.getClockOutLocation())).append(',').append(r.getWorkedMinutes()==null?"":r.getWorkedMinutes()).append(',')
            .append(csv(r.getStatusLabel())).append(',').append(csv(r.getRemark())).append("\r\n");}
        String filename="attendance-"+(ym==null?YearMonth.now(AttendanceService.TAIPEI_ZONE):ym)+".csv";
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=\""+filename+"\"")
                .contentType(new MediaType("text","csv",StandardCharsets.UTF_8)).body(csv.toString().getBytes(StandardCharsets.UTF_8));
    }
    private String csv(String value){if(value==null)return "\"\"";String safe=value;if(safe.matches("^[\\s]*[=+\\-@].*"))safe="'"+safe;return "\""+safe.replace("\"","\"\"")+"\"";}
}

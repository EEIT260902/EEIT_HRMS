package com.eeit.hrms.employee.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.employee.dto.EmployeeSaveRequest;
import com.eeit.hrms.employee.dto.EmployeeSelfProfileUpdateRequest;
import com.eeit.hrms.employee.dto.EmployeeSummaryDto;
import com.eeit.hrms.employee.dto.JobHistoryDto;
import com.eeit.hrms.employee.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/employee")
public class EmployeeApiController {

    private final EmployeeService employeeService;

    public EmployeeApiController(EmployeeService employeeService) {
        this.employeeService = employeeService;
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyAuthority('EMPLOYEE_READ','EMPLOYEE_MANAGE')")
    public ApiResponse<List<EmployeeSummaryDto>> list() {
        return ApiResponse.ok(employeeService.findVisibleEmployees());
    }

    @GetMapping("/employees/preview-no")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ApiResponse<Map<String, String>> previewEmployeeNo(@RequestParam(required = false) Long departmentId) {
        String generated = employeeService.generateTimestampEmployeeNo(departmentId);
        return ApiResponse.ok(Map.of("employeeNo", generated));
    }

    @GetMapping("/employees/import-template")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ResponseEntity<byte[]> downloadCsvTemplate() {
        String csv = "\uFEFFfullName,email,phone,departmentCode,positionCode,hireDate,employmentStatus,cardUid,employeeNo\r\n"
                + "張雅筑,yachu.chang@eeit-hrms.local,0918-222-333,IT,SR_ENG,2026-12-28,PROBATION,CARD-IT-0108,\r\n"
                + "林柏宇,poyu.lin@eeit-hrms.local,0926-555-777,HR,STAFF,2026-12-28,INTERN,,\r\n";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"employee_import_template.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/employees/import-csv")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ApiResponse<Map<String, Integer>> importCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "true") boolean createAccounts) {
        int count = employeeService.importEmployeesFromCsv(file, createAccounts);
        return ApiResponse.ok("已完成批次匯入，共新增 " + count + " 位員工", Map.of("importedCount", count));
    }

    @GetMapping("/employees/{id}")
    @PreAuthorize("hasAnyAuthority('EMPLOYEE_READ','EMPLOYEE_MANAGE')")
    public ApiResponse<EmployeeSummaryDto> detail(@PathVariable Long id) {
        return ApiResponse.ok(employeeService.getById(id));
    }

    @GetMapping("/employees/{id}/histories")
    @PreAuthorize("hasAnyAuthority('EMPLOYEE_READ','EMPLOYEE_MANAGE')")
    public ApiResponse<List<JobHistoryDto>> histories(@PathVariable Long id) {
        return ApiResponse.ok(employeeService.getJobHistories(id));
    }

    @PostMapping("/employees")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ApiResponse<EmployeeSummaryDto> create(@Valid @RequestBody EmployeeSaveRequest req) {
        return ApiResponse.ok("員工建檔完成", employeeService.createEmployee(req));
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ApiResponse<EmployeeSummaryDto> update(@PathVariable Long id,
                                                  @Valid @RequestBody EmployeeSaveRequest req) {
        return ApiResponse.ok("員工資料已更新", employeeService.updateEmployee(id, req));
    }

    @PutMapping("/profile")
    public ApiResponse<EmployeeSummaryDto> updateMyProfile(@Valid @RequestBody EmployeeSelfProfileUpdateRequest req) {
        return ApiResponse.ok("個人聯絡資訊已更新", employeeService.updateMyProfile(req));
    }
}

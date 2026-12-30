package com.eeit.hrms.employee.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.employee.dto.DepartmentDto;
import com.eeit.hrms.employee.service.DepartmentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employee/departments")
public class DepartmentApiController {

    private final DepartmentService departmentService;

    public DepartmentApiController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('DEPT_READ','DEPT_MANAGE')")
    public ApiResponse<List<DepartmentDto>> list() {
        return ApiResponse.ok(departmentService.findAll());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DEPT_MANAGE')")
    public ApiResponse<DepartmentDto> create(@Valid @RequestBody DepartmentDto.SaveRequest req) {
        return ApiResponse.ok("部門新增完成", departmentService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('DEPT_MANAGE')")
    public ApiResponse<DepartmentDto> update(@PathVariable Long id,
                                             @Valid @RequestBody DepartmentDto.SaveRequest req) {
        return ApiResponse.ok("部門變更已儲存", departmentService.update(id, req));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('DEPT_MANAGE')")
    public ApiResponse<DepartmentDto> toggleStatus(@PathVariable Long id,
                                                   @RequestParam boolean active) {
        String msg = active ? "部門已啟用" : "部門已裁撤";
        return ApiResponse.ok(msg, departmentService.toggleActive(id, active));
    }
}

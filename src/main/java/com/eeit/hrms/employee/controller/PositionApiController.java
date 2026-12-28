package com.eeit.hrms.employee.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.employee.dto.PositionDto;
import com.eeit.hrms.employee.service.PositionService;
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
@RequestMapping("/api/employee/positions")
public class PositionApiController {

    private final PositionService positionService;

    public PositionApiController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('POSITION_READ','POSITION_MANAGE')")
    public ApiResponse<List<PositionDto>> list() {
        return ApiResponse.ok(positionService.findAll());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('POSITION_MANAGE')")
    public ApiResponse<PositionDto> create(@Valid @RequestBody PositionDto.SaveRequest req) {
        return ApiResponse.ok("職位建立成功", positionService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('POSITION_MANAGE')")
    public ApiResponse<PositionDto> update(@PathVariable Long id,
                                           @Valid @RequestBody PositionDto.SaveRequest req) {
        return ApiResponse.ok("職位更新成功", positionService.update(id, req));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('POSITION_MANAGE')")
    public ApiResponse<PositionDto> toggleStatus(@PathVariable Long id,
                                                 @RequestParam boolean active) {
        String msg = active ? "職位已啟用" : "職位已停用";
        return ApiResponse.ok(msg, positionService.toggleActive(id, active));
    }
}

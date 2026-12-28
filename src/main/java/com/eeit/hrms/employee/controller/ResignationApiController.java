package com.eeit.hrms.employee.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.employee.dto.ResignationDto;
import com.eeit.hrms.employee.service.ResignationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/employee/resignations")
public class ResignationApiController {

    private final ResignationService resignationService;

    public ResignationApiController(ResignationService resignationService) {
        this.resignationService = resignationService;
    }

    @GetMapping
    public ApiResponse<List<ResignationDto>> list() {
        return ApiResponse.ok(resignationService.findVisibleRequests());
    }

    @PostMapping
    public ApiResponse<ResignationDto> submit(@Valid @RequestBody ResignationDto.SubmitRequest req) {
        return ApiResponse.ok("離職申請已送出，待直屬主管審核", resignationService.submitMyResignation(req));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<ResignationDto> cancel(@PathVariable Long id) {
        return ApiResponse.ok("離職申請已撤回", resignationService.cancelMyResignation(id));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAuthority('RESIGNATION_REVIEW')")
    public ApiResponse<ResignationDto> review(@PathVariable Long id,
                                              @Valid @RequestBody ResignationDto.ReviewRequest req) {
        String msg = "APPROVED".equalsIgnoreCase(req.decision())
                ? "已核准離職申請"
                : "已退回離職申請";
        return ApiResponse.ok(msg, resignationService.reviewResignation(id, req));
    }

    @PostMapping("/{id}/execute-termination")
    @PreAuthorize("hasAuthority('RESIGNATION_EXECUTE')")
    public ApiResponse<ResignationDto> executeTermination(
            @PathVariable Long id,
            @RequestBody(required = false) ResignationDto.ExecuteTerminationRequest req) {
        return ApiResponse.ok("已完成離職生效作業", resignationService.executeTermination(id, req));
    }
}

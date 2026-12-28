package com.eeit.hrms.common.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.util.AvatarStorageService;
import com.eeit.hrms.employee.repository.EmployeeRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
public class AvatarApiController {

    private final AvatarStorageService avatarStorageService;
    private final CurrentUserProvider currentUserProvider;
    private final EmployeeRepository employeeRepository;

    public AvatarApiController(AvatarStorageService avatarStorageService,
                               CurrentUserProvider currentUserProvider,
                               EmployeeRepository employeeRepository) {
        this.avatarStorageService = avatarStorageService;
        this.currentUserProvider = currentUserProvider;
        this.employeeRepository = employeeRepository;
    }

    @PostMapping("/api/common/avatar/me")
    public ApiResponse<Map<String, String>> uploadMyAvatar(@RequestParam("file") MultipartFile file) {
        Long userId = currentUserProvider.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("請先登入系統");
        }
        Long empId = currentUserProvider.getCurrentEmployeeId();
        String url = avatarStorageService.saveAccountAvatar(userId, empId, file);
        return ApiResponse.ok("個人頭像已更新", Map.of("avatarUrl", url));
    }

    @DeleteMapping("/api/common/avatar/me")
    public ApiResponse<Void> deleteMyAvatar() {
        Long userId = currentUserProvider.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("請先登入系統");
        }
        avatarStorageService.deleteAccountAvatar(userId, currentUserProvider.getCurrentEmployeeId());
        return ApiResponse.okMessage("已恢復預設頭像");
    }

    @PostMapping("/api/employee/employees/{id}/avatar")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ApiResponse<Map<String, String>> uploadEmployeeAvatar(@PathVariable Long id,
                                                                 @RequestParam("file") MultipartFile file) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException("查無指定的員工資料");
        }
        String url = avatarStorageService.saveEmployeeAvatar(id, file);
        return ApiResponse.ok("員工頭像已更新", Map.of("avatarUrl", url));
    }

    @DeleteMapping("/api/employee/employees/{id}/avatar")
    @PreAuthorize("hasAuthority('EMPLOYEE_MANAGE')")
    public ApiResponse<Void> deleteEmployeeAvatar(@PathVariable Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException("查無指定的員工資料");
        }
        avatarStorageService.deleteEmployeeAvatar(id);
        return ApiResponse.okMessage("已移除員工自訂頭像");
    }
}

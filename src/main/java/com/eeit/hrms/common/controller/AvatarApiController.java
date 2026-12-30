package com.eeit.hrms.common.controller;

import com.eeit.hrms.common.dto.ApiResponse;
import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.common.util.AvatarStorageService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
public class AvatarApiController {

    private final AvatarStorageService avatarStorageService;
    private final CurrentUserProvider currentUserProvider;

    public AvatarApiController(AvatarStorageService avatarStorageService,
                               CurrentUserProvider currentUserProvider) {
        this.avatarStorageService = avatarStorageService;
        this.currentUserProvider = currentUserProvider;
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
}

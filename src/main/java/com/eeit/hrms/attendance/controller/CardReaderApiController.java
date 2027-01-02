package com.eeit.hrms.attendance.controller;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eeit.hrms.attendance.dto.AttendanceRecordDto;
import com.eeit.hrms.attendance.dto.CardPunchRequest;
import com.eeit.hrms.attendance.service.AttendanceService;
import com.eeit.hrms.common.dto.ApiResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/attendance/card-reader")
public class CardReaderApiController {
    private final AttendanceService attendanceService;
    private final String configuredApiKey;

    public CardReaderApiController(AttendanceService attendanceService,
            @Value("${hrms.attendance.card-reader.api-key:}") String configuredApiKey) {
        this.attendanceService = attendanceService;
        this.configuredApiKey = configuredApiKey == null ? "" : configuredApiKey;
    }

    /** Device-to-server endpoint. A dedicated API key is required; no browser session or CSRF token. */
    @PostMapping("/punch")
    public ResponseEntity<?> punch(
            @RequestHeader(name = "X-Card-Reader-Key", required = false) String suppliedKey,
            @Valid @RequestBody CardPunchRequest request) {
        if (configuredApiKey.isBlank()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(ApiResponse.fail("尚未設定門禁讀卡機 API Key，請先設定 hrms.attendance.card-reader.api-key"));
        }
        if (suppliedKey == null || !MessageDigest.isEqual(
                configuredApiKey.getBytes(StandardCharsets.UTF_8), suppliedKey.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.fail("門禁讀卡機驗證失敗"));
        }
        AttendanceRecordDto result = attendanceService.punchCard(request);
        return ResponseEntity.ok(ApiResponse.ok("門禁刷卡已處理", result));
    }
}

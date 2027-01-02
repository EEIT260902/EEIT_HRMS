package com.eeit.hrms.security.service;

import com.eeit.hrms.common.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DynamicKeyService {

    private static final long KEY_TTL_SECONDS = 90L;
    private static final String ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private final SecureRandom secureRandom = new SecureRandom();
    private final Map<Long, IssuedKey> activeKeys = new ConcurrentHashMap<>();
    private final AuditLogService auditLogService;

    public DynamicKeyService(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    public DynamicKeyResponse generateKey(Long operatorUserId, String actionSummary) {
        if (operatorUserId == null) {
            throw new BusinessException("請先登入管理員帳號後再申請動態授權金鑰");
        }
        StringBuilder sb = new StringBuilder(9);
        for (int i = 0; i < 8; i++) {
            if (i == 4) {
                sb.append('-');
            }
            sb.append(ALPHABET.charAt(secureRandom.nextInt(ALPHABET.length())));
        }
        String code = sb.toString();
        Instant expiresAt = Instant.now().plusSeconds(KEY_TTL_SECONDS);
        activeKeys.put(operatorUserId, new IssuedKey(code, expiresAt));

        auditLogService.record(operatorUserId, "DYNAMIC_KEY_ISSUED", "SEC",
                "dynamic_key", String.valueOf(operatorUserId), "SUCCESS", null,
                "核發權限異動動態金鑰" + (actionSummary != null && !actionSummary.isBlank() ? "：" + actionSummary : ""));

        return new DynamicKeyResponse(code, KEY_TTL_SECONDS, expiresAt);
    }

    public void verifyAndConsume(Long operatorUserId, String inputKey, String targetAction) {
        if (operatorUserId == null) {
            throw new BusinessException("登入狀態已逾時，請重新登入");
        }
        if (inputKey == null || inputKey.isBlank()) {
            throw new BusinessException("此項權限變更需通過動態金鑰授權，請先取得並輸入動態金鑰");
        }
        String normalized = inputKey.trim().toUpperCase();
        IssuedKey issued = activeKeys.get(operatorUserId);

        if (issued == null || Instant.now().isAfter(issued.expiresAt())) {
            activeKeys.remove(operatorUserId);
            auditLogService.record(operatorUserId, "DYNAMIC_KEY_EXPIRED", "SEC",
                    "dynamic_key", targetAction, "DENIED", null, "動態授權金鑰不存在或已逾時");
            throw new BusinessException("動態授權金鑰已逾時或尚未申請，請重新取得金鑰");
        }

        if (!issued.code().equals(normalized)) {
            auditLogService.record(operatorUserId, "DYNAMIC_KEY_MISMATCH", "SEC",
                    "dynamic_key", targetAction, "DENIED", null, "動態授權金鑰驗證未通過");
            throw new BusinessException("動態授權金鑰輸入錯誤，請確認後再試");
        }

        activeKeys.remove(operatorUserId);
    }

    private record IssuedKey(String code, Instant expiresAt) {
    }

    public record DynamicKeyResponse(String dynamicKey, long ttlSeconds, Instant expiresAt) {
    }
}

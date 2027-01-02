package com.eeit.hrms.security.service;

import com.eeit.hrms.security.dto.AuditLogItemDto;
import com.eeit.hrms.security.entity.AuditLog;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.repository.AuditLogRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class AuditLogQueryService {

    private static final Map<String, String> EVENT_LABELS = Map.ofEntries(
            Map.entry("AUTH_LOGIN", "帳號登入成功"),
            Map.entry("AUTH_LOGIN_FAIL", "登入驗證失敗"),
            Map.entry("AUTH_PORTAL_MISMATCH", "跨入口登入攔截"),
            Map.entry("ACCESS_DENIED", "權限不足拒絕存取"),
            Map.entry("DYNAMIC_KEY_ISSUED", "核發動態授權金鑰"),
            Map.entry("DYNAMIC_KEY_EXPIRED", "動態金鑰逾時"),
            Map.entry("DYNAMIC_KEY_MISMATCH", "動態金鑰驗證未通過"),
            Map.entry("USER_CREATE", "建立系統帳號"),
            Map.entry("USER_ROLES_UPDATE", "變更帳號角色"),
            Map.entry("USER_BIND_EMPLOYEE", "更新帳號關聯人員"),
            Map.entry("USER_CUSTOM_PERM_GRANT", "授予個人客製權限"),
            Map.entry("USER_CUSTOM_PERM_REVOKE", "移除個人客製權限"),
            Map.entry("USER_ENABLE", "啟用系統帳號"),
            Map.entry("USER_DISABLE", "停用系統帳號"),
            Map.entry("USER_UNLOCK", "解除帳號鎖定"),
            Map.entry("USER_RESET_PASSWORD", "管理員重設密碼"),
            Map.entry("USER_SELF_PASSWORD_CHANGE", "使用者變更密碼"),
            Map.entry("USER_SELF_PASSWORD_FAIL", "變更密碼驗證失敗"),
            Map.entry("ROLE_CREATE", "新增角色範本"),
            Map.entry("ROLE_ENABLE", "啟用角色範本"),
            Map.entry("ROLE_DISABLE", "停用角色範本"),
            Map.entry("ROLE_MATRIX_UPDATE", "更新角色權限設定"),
            Map.entry("SENSITIVE_REQ_SUBMIT", "提出敏感權限雙人覆核"),
            Map.entry("SENSITIVE_REQ_REVIEW", "覆核敏感權限申請"),
            Map.entry("SENSITIVE_REQ_EXECUTE", "執行雙人覆核授權"),
            Map.entry("DEPT_CREATE", "新增部門"),
            Map.entry("DEPT_UPDATE", "更新部門資料"),
            Map.entry("DEPT_ENABLE", "啟用部門"),
            Map.entry("DEPT_DISABLE", "停用部門"),
            Map.entry("POSITION_CREATE", "新增職位"),
            Map.entry("POSITION_UPDATE", "更新職位資料"),
            Map.entry("POSITION_ENABLE", "啟用職位"),
            Map.entry("POSITION_DISABLE", "停用職位"),
            Map.entry("EMPLOYEE_CREATE", "新增員工建檔"),
            Map.entry("EMPLOYEE_IMPORT_CSV", "批次匯入員工名冊"),
            Map.entry("EMPLOYEE_UPDATE", "更新員工資料與異動"),
            Map.entry("RESIGNATION_SUBMIT", "提出離職申請"),
            Map.entry("RESIGNATION_REVIEW", "審核離職申請"),
            Map.entry("RESIGNATION_EXECUTE_TERMINATE", "辦理離退生效結案")
    );

    private final AuditLogRepository auditLogRepository;
    private final UserAccountRepository userAccountRepository;

    public AuditLogQueryService(AuditLogRepository auditLogRepository,
                                UserAccountRepository userAccountRepository) {
        this.auditLogRepository = auditLogRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public List<AuditLogItemDto> findRecentLogs() {
        return toDtos(auditLogRepository.findTop15ByOrderByCreatedAtDesc());
    }

    public List<AuditLogItemDto> searchLogs(String result, String moduleCode, String keyword) {
        List<AuditLog> raw = auditLogRepository.searchLogs(
                trimOrNull(result),
                trimOrNull(moduleCode),
                trimOrNull(keyword),
                PageRequest.of(0, 200)
        );
        return toDtos(raw);
    }

    public long countSecurityDeniedOrFailed() {
        return auditLogRepository.countByResultIn(List.of("DENIED", "FAILURE"));
    }

    private List<AuditLogItemDto> toDtos(List<AuditLog> logs) {
        Map<Long, UserAccount> userMap = new LinkedHashMap<>();
        for (UserAccount u : userAccountRepository.findAllWithEmployee()) {
            userMap.put(u.getUserId(), u);
        }

        return logs.stream().map(a -> {
            UserAccount actor = a.getActorUserId() != null ? userMap.get(a.getActorUserId()) : null;
            String uname = actor != null ? actor.getUsername() : (a.getActorUserId() != null ? "UID#" + a.getActorUserId() : "未登入");
            String dname = (actor != null && actor.getEmployee() != null)
                    ? actor.getEmployee().getFullName()
                    : (actor != null ? "系統管理員" : "-");
            return new AuditLogItemDto(
                    a.getAuditId(),
                    a.getActorUserId(),
                    uname,
                    dname,
                    a.getEventCode(),
                    EVENT_LABELS.getOrDefault(a.getEventCode(), a.getEventCode()),
                    a.getModuleCode(),
                    a.getResourceType(),
                    a.getResourceId(),
                    a.getResult(),
                    a.getIpAddress(),
                    a.getChangeSummary(),
                    a.getCreatedAt()
            );
        }).toList();
    }

    private String trimOrNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}

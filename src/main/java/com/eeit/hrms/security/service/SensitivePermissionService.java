package com.eeit.hrms.security.service;

import com.eeit.hrms.common.exception.BusinessException;
import com.eeit.hrms.common.exception.ForbiddenOperationException;
import com.eeit.hrms.common.exception.ResourceNotFoundException;
import com.eeit.hrms.common.security.CurrentUserProvider;
import com.eeit.hrms.security.dto.SensitivePermissionRequestDto;
import com.eeit.hrms.security.entity.Permission;
import com.eeit.hrms.security.entity.PermissionChangeApproval;
import com.eeit.hrms.security.entity.PermissionChangeRequest;
import com.eeit.hrms.security.entity.UserAccount;
import com.eeit.hrms.security.entity.UserPermissionGrant;
import com.eeit.hrms.security.repository.PermissionChangeApprovalRepository;
import com.eeit.hrms.security.repository.PermissionChangeRequestRepository;
import com.eeit.hrms.security.repository.PermissionRepository;
import com.eeit.hrms.security.repository.UserAccountRepository;
import com.eeit.hrms.security.repository.UserPermissionGrantRepository;
import com.eeit.hrms.security.repository.UserRoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class SensitivePermissionService {

    private static final Set<String> VALID_SCOPES = Set.of("SELF", "DIRECT_REPORTS", "ASSIGNED", "ALL");

    private final PermissionChangeRequestRepository requestRepository;
    private final PermissionChangeApprovalRepository approvalRepository;
    private final UserAccountRepository userAccountRepository;
    private final UserRoleRepository userRoleRepository;
    private final PermissionRepository permissionRepository;
    private final UserPermissionGrantRepository grantRepository;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;
    private final JsonMapper jsonMapper;

    public SensitivePermissionService(PermissionChangeRequestRepository requestRepository,
                                      PermissionChangeApprovalRepository approvalRepository,
                                      UserAccountRepository userAccountRepository,
                                      UserRoleRepository userRoleRepository,
                                      PermissionRepository permissionRepository,
                                      UserPermissionGrantRepository grantRepository,
                                      CurrentUserProvider currentUserProvider,
                                      AuditLogService auditLogService,
                                      JsonMapper jsonMapper) {
        this.requestRepository = requestRepository;
        this.approvalRepository = approvalRepository;
        this.userAccountRepository = userAccountRepository;
        this.userRoleRepository = userRoleRepository;
        this.permissionRepository = permissionRepository;
        this.grantRepository = grantRepository;
        this.currentUserProvider = currentUserProvider;
        this.auditLogService = auditLogService;
        this.jsonMapper = jsonMapper;
    }

    @Transactional(readOnly = true)
    public List<SensitivePermissionRequestDto> findAllRequests() {
        List<PermissionChangeRequest> requests = requestRepository.findAllByOrderByCreatedAtDesc();
        return mapRequests(requests);
    }

    @Transactional(readOnly = true)
    public List<SensitivePermissionRequestDto> findPendingOrApprovedRequests() {
        List<PermissionChangeRequest> requests = requestRepository.findByStatusInOrderByCreatedAtDesc(
                List.of("PENDING", "APPROVED"));
        return mapRequests(requests);
    }

    @Transactional(readOnly = true)
    public long countActionableRequests() {
        return requestRepository.countByStatusIn(List.of("PENDING", "APPROVED"));
    }

    @Transactional
    public SensitivePermissionRequestDto submitRequest(SensitivePermissionRequestDto.SubmitRequest req) {
        Long requesterId = currentUserProvider.getCurrentUserId();
        if (requesterId == null) {
            throw new BusinessException("請先登入管理員帳號");
        }
        if (Objects.equals(requesterId, req.targetUserId())) {
            throw new BusinessException("依權限分立原則，無法為本人帳號發起敏感權限申請");
        }

        UserAccount targetUser = userAccountRepository.findByIdWithEmployee(req.targetUserId())
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的受益帳號"));
        Permission perm = permissionRepository.findById(req.permissionId())
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的功能權限"));

        String scope = req.dataScope().trim().toUpperCase();
        if (!VALID_SCOPES.contains(scope)) {
            throw new BusinessException("資料範圍設定不正確");
        }

        boolean targetIsSysAdmin = userRoleRepository.findActiveRolesByUserId(req.targetUserId()).stream()
                .anyMatch(ur -> "SYS_ADMIN".equalsIgnoreCase(ur.getRole().getRoleCode()))
                || targetUser.getEmployee() == null;
        if (targetIsSysAdmin && perm.getPermissionCode().startsWith("SALARY_")) {
            throw new BusinessException("系統管理員帳號依職責分離規範，無法申請薪酬相關權限");
        }

        int validDays = req.validDays() > 0 ? req.validDays() : 30;
        Map<String, Object> payloadMap = new LinkedHashMap<>();
        payloadMap.put("actionType", "GRANT_USER_PERMISSION");
        payloadMap.put("targetUserId", targetUser.getUserId());
        payloadMap.put("permissionId", perm.getPermissionId());
        payloadMap.put("permissionCode", perm.getPermissionCode());
        payloadMap.put("dataScope", scope);
        payloadMap.put("validDays", validDays);

        String payloadJson = jsonMapper.writeValueAsString(payloadMap);
        byte[] payloadHash = sha256(payloadJson);

        PermissionChangeRequest entity = new PermissionChangeRequest();
        entity.setRequestedBy(requesterId);
        entity.setActionType("GRANT_USER_PERMISSION");
        entity.setTargetUserId(targetUser.getUserId());
        entity.setPermissionId(perm.getPermissionId());
        entity.setDataScope(scope);
        entity.setRequestPayload(payloadJson);
        entity.setPayloadHash(payloadHash);
        entity.setReason(req.reason().trim());
        entity.setStatus("PENDING");
        entity.setExpiresAt(LocalDateTime.now().plusDays(7));

        PermissionChangeRequest saved = requestRepository.save(entity);
        auditLogService.record(requesterId, "SENSITIVE_REQ_SUBMIT", "SEC",
                "permission_change_requests", String.valueOf(saved.getRequestId()),
                "SUCCESS", null,
                "提出敏感權限雙人覆核申請：" + targetUser.getUsername() + " -> " + perm.getPermissionCode());

        return mapRequests(List.of(saved)).get(0);
    }

    @Transactional
    public SensitivePermissionRequestDto reviewRequest(Long requestId,
                                                       SensitivePermissionRequestDto.ReviewRequest reviewReq) {
        Long approverId = currentUserProvider.getCurrentUserId();
        if (approverId == null) {
            throw new BusinessException("請先登入管理員帳號");
        }

        PermissionChangeRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的敏感權限申請單"));

        if (!"PENDING".equals(req.getStatus())) {
            throw new BusinessException("此申請單目前狀態為 " + req.getStatus() + "，無法重複覆核");
        }
        if (req.getExpiresAt().isBefore(LocalDateTime.now())) {
            req.setStatus("EXPIRED");
            requestRepository.save(req);
            throw new BusinessException("此申請單已超過覆核有效期限");
        }
        if (Objects.equals(approverId, req.getRequestedBy())) {
            throw new ForbiddenOperationException("依雙人覆核（四眼原則）規範，申請提出人不可自行覆核，請由另一位管理員簽核");
        }
        if (Objects.equals(approverId, req.getTargetUserId())) {
            throw new ForbiddenOperationException("受益帳號本人不可覆核自己的權限申請");
        }

        String decision = reviewReq.decision().trim().toUpperCase();
        if (!"APPROVED".equals(decision) && !"REJECTED".equals(decision)) {
            throw new BusinessException("覆核決定僅允許核准或退回");
        }

        PermissionChangeApproval approval = new PermissionChangeApproval();
        approval.setId(new PermissionChangeApproval.Id(requestId, approverId));
        approval.setDecision(decision);
        approval.setApprovedPayloadHash(req.getPayloadHash());
        approval.setComment(reviewReq.comment() != null && !reviewReq.comment().isBlank()
                ? reviewReq.comment().trim() : null);
        approvalRepository.save(approval);

        req.setStatus(decision);
        PermissionChangeRequest saved = requestRepository.save(req);

        auditLogService.record(approverId, "SENSITIVE_REQ_REVIEW", "SEC",
                "permission_change_requests", String.valueOf(requestId),
                "SUCCESS", null, "雙人覆核結果：" + decision + "（申請單 #" + requestId + "）");

        return mapRequests(List.of(saved)).get(0);
    }

    @Transactional
    public SensitivePermissionRequestDto executeApprovedRequest(Long requestId) {
        Long executorId = currentUserProvider.getCurrentUserId();
        if (executorId == null) {
            throw new BusinessException("請先登入管理員帳號");
        }

        PermissionChangeRequest req = requestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("查無指定的敏感權限申請單"));

        if (!"APPROVED".equals(req.getStatus())) {
            throw new BusinessException("僅限已完成第二人覆核通過之申請單可執行授權");
        }
        if (req.getExpiresAt().isBefore(LocalDateTime.now())) {
            req.setStatus("EXPIRED");
            requestRepository.save(req);
            throw new BusinessException("此申請單已超過有效執行期限");
        }

        List<PermissionChangeApproval> approvals = approvalRepository.findById_RequestIdOrderByDecidedAtAsc(requestId);
        PermissionChangeApproval validApproval = approvals.stream()
                .filter(a -> "APPROVED".equals(a.getDecision())
                        && !Objects.equals(a.getId().getApproverUserId(), req.getRequestedBy())
                        && MessageDigest.isEqual(req.getPayloadHash(), a.getApprovedPayloadHash()))
                .findFirst()
                .orElseThrow(() -> new BusinessException("找不到相符的第二人覆核簽章，拒絕執行"));

        UserAccount targetUser = userAccountRepository.findByIdWithEmployee(req.getTargetUserId())
                .orElseThrow(() -> new ResourceNotFoundException("查無受益帳號"));
        Permission perm = permissionRepository.findById(req.getPermissionId())
                .orElseThrow(() -> new ResourceNotFoundException("查無功能權限"));

        int validDays = extractValidDays(req.getRequestPayload());
        LocalDateTime now = LocalDateTime.now();

        for (UserPermissionGrant oldGrant : grantRepository.findActiveGrantsByUserId(targetUser.getUserId(), now)) {
            if (Objects.equals(oldGrant.getPermission().getPermissionId(), perm.getPermissionId())) {
                oldGrant.setRevokedBy(executorId);
                oldGrant.setRevokedAt(now);
                grantRepository.save(oldGrant);
            }
        }

        Long granterId = Objects.equals(executorId, targetUser.getUserId())
                ? validApproval.getId().getApproverUserId()
                : executorId;

        UserPermissionGrant grant = new UserPermissionGrant();
        grant.setUser(targetUser);
        grant.setPermission(perm);
        grant.setDataScope(req.getDataScope() != null ? req.getDataScope() : "ALL");
        grant.setValidFrom(now);
        grant.setValidUntil(now.plusDays(validDays));
        grant.setGrantedBy(granterId);
        grant.setReason("[雙人覆核 #" + requestId + "] " + (req.getReason().length() > 260
                ? req.getReason().substring(0, 260) : req.getReason()));
        UserPermissionGrant savedGrant = grantRepository.save(grant);

        targetUser.bumpSecurityVersion();
        userAccountRepository.save(targetUser);

        req.setTargetGrantId(savedGrant.getGrantId());
        req.setStatus("EXECUTED");
        req.setExecutedBy(executorId);
        req.setExecutedAt(now);
        PermissionChangeRequest savedReq = requestRepository.save(req);

        auditLogService.record(executorId, "SENSITIVE_REQ_EXECUTE", "SEC",
                "permission_change_requests", String.valueOf(requestId),
                "SUCCESS", null,
                "動態金鑰驗證通過並執行雙人覆核授權：" + targetUser.getUsername() + " -> " + perm.getPermissionCode());

        return mapRequests(List.of(savedReq)).get(0);
    }

    private List<SensitivePermissionRequestDto> mapRequests(List<PermissionChangeRequest> requests) {
        if (requests.isEmpty()) {
            return List.of();
        }
        Map<Long, UserAccount> userMap = new LinkedHashMap<>();
        for (UserAccount u : userAccountRepository.findAllWithEmployee()) {
            userMap.put(u.getUserId(), u);
        }
        Map<Long, Permission> permMap = new LinkedHashMap<>();
        for (Permission p : permissionRepository.findAll()) {
            permMap.put(p.getPermissionId(), p);
        }
        Map<Long, List<PermissionChangeApproval>> approvalsMap = new LinkedHashMap<>();
        for (PermissionChangeApproval ap : approvalRepository.findAllByOrderByDecidedAtAsc()) {
            approvalsMap.computeIfAbsent(ap.getId().getRequestId(), k -> new ArrayList<>()).add(ap);
        }

        List<SensitivePermissionRequestDto> out = new ArrayList<>();
        for (PermissionChangeRequest r : requests) {
            UserAccount requester = userMap.get(r.getRequestedBy());
            UserAccount target = userMap.get(r.getTargetUserId());
            UserAccount executor = r.getExecutedBy() != null ? userMap.get(r.getExecutedBy()) : null;
            Permission perm = permMap.get(r.getPermissionId());

            List<SensitivePermissionRequestDto.ApprovalRecordItem> apItems = approvalsMap
                    .getOrDefault(r.getRequestId(), List.of())
                    .stream()
                    .map(ap -> {
                        UserAccount approver = userMap.get(ap.getId().getApproverUserId());
                        return new SensitivePermissionRequestDto.ApprovalRecordItem(
                                ap.getId().getApproverUserId(),
                                formatUserLabel(approver, ap.getId().getApproverUserId()),
                                ap.getDecision(),
                                ap.getComment(),
                                ap.getDecidedAt()
                        );
                    })
                    .toList();

            out.add(new SensitivePermissionRequestDto(
                    r.getRequestId(),
                    r.getRequestedBy(),
                    formatUserLabel(requester, r.getRequestedBy()),
                    r.getTargetUserId(),
                    target != null ? target.getUsername() : ("UID#" + r.getTargetUserId()),
                    formatUserLabel(target, r.getTargetUserId()),
                    r.getPermissionId(),
                    perm != null ? perm.getPermissionCode() : "-",
                    perm != null ? perm.getPermissionName() : "-",
                    perm != null ? perm.getModuleCode() : "SEC",
                    r.getDataScope(),
                    extractValidDays(r.getRequestPayload()),
                    r.getReason(),
                    r.getStatus(),
                    r.getExpiresAt(),
                    r.getExecutedBy(),
                    executor != null ? formatUserLabel(executor, r.getExecutedBy()) : null,
                    r.getExecutedAt(),
                    r.getCreatedAt(),
                    apItems
            ));
        }
        return out;
    }

    private String formatUserLabel(UserAccount u, Long fallbackId) {
        if (u == null) {
            return fallbackId != null ? ("UID#" + fallbackId) : "系統";
        }
        if (u.getEmployee() != null) {
            return u.getEmployee().getFullName() + " (" + u.getUsername() + ")";
        }
        return u.getUsername();
    }

    @SuppressWarnings("unchecked")
    private int extractValidDays(String payloadJson) {
        try {
            Map<String, Object> m = jsonMapper.readValue(payloadJson, Map.class);
            Object v = m.get("validDays");
            if (v instanceof Number n) {
                return n.intValue();
            }
        } catch (Exception ignored) {
        }
        return 30;
    }

    private byte[] sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return md.digest(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("計算 SHA-256 失敗", ex);
        }
    }
}

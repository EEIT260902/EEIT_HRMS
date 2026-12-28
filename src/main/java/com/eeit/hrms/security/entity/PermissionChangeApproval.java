package com.eeit.hrms.security.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "permission_change_approvals")
public class PermissionChangeApproval {

    @EmbeddedId
    private Id id = new Id();

    @Column(name = "decision", nullable = false, length = 20)
    private String decision;

    @Column(name = "approved_payload_hash", nullable = false, columnDefinition = "binary(32)")
    private byte[] approvedPayloadHash;

    @Column(name = "comment", length = 500)
    private String comment;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private LocalDateTime decidedAt;

    @PrePersist
    public void prePersist() {
        if (this.decidedAt == null) {
            this.decidedAt = LocalDateTime.now();
        }
    }

    public Id getId() {
        return id;
    }

    public void setId(Id id) {
        this.id = id;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public byte[] getApprovedPayloadHash() {
        return approvedPayloadHash;
    }

    public void setApprovedPayloadHash(byte[] approvedPayloadHash) {
        this.approvedPayloadHash = approvedPayloadHash;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public LocalDateTime getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(LocalDateTime decidedAt) {
        this.decidedAt = decidedAt;
    }

    @Embeddable
    public static class Id implements Serializable {
        @Column(name = "request_id")
        private Long requestId;

        @Column(name = "approver_user_id")
        private Long approverUserId;

        public Id() {
        }

        public Id(Long requestId, Long approverUserId) {
            this.requestId = requestId;
            this.approverUserId = approverUserId;
        }

        public Long getRequestId() {
            return requestId;
        }

        public void setRequestId(Long requestId) {
            this.requestId = requestId;
        }

        public Long getApproverUserId() {
            return approverUserId;
        }

        public void setApproverUserId(Long approverUserId) {
            this.approverUserId = approverUserId;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof Id that)) return false;
            return Objects.equals(requestId, that.requestId) && Objects.equals(approverUserId, that.approverUserId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(requestId, approverUserId);
        }
    }
}

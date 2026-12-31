package com.bmu.blog.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 系统操作审计日志实体（对应数据库表 sys_operation_log）
 */
@Entity
@Table(
        name = "sys_operation_log",
        indexes = {
                @Index(name = "idx_oplog_created", columnList = "created_at"),
                @Index(name = "idx_oplog_module", columnList = "module")
        }
)
public class OperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String operator;

    @Column(name = "operator_role", nullable = false, length = 20)
    private String operatorRole = "USER";

    @Column(nullable = false, length = 50)
    private String module;

    @Column(nullable = false, length = 100)
    private String action;

    @Column(name = "request_method", nullable = false, length = 12)
    private String requestMethod;

    @Column(name = "request_uri", nullable = false, length = 200)
    private String requestUri;

    @Column(name = "client_ip", length = 64)
    private String clientIp;

    @Column(nullable = false)
    private boolean success = true;

    @Column(name = "cost_ms", nullable = false)
    private long costMs;

    @Column(length = 255)
    private String detail;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public String getOperatorRole() {
        return operatorRole;
    }

    public void setOperatorRole(String operatorRole) {
        this.operatorRole = operatorRole;
    }

    public String getModule() {
        return module;
    }

    public void setModule(String module) {
        this.module = module;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getRequestMethod() {
        return requestMethod;
    }

    public void setRequestMethod(String requestMethod) {
        this.requestMethod = requestMethod;
    }

    public String getRequestUri() {
        return requestUri;
    }

    public void setRequestUri(String requestUri) {
        this.requestUri = requestUri;
    }

    public String getClientIp() {
        return clientIp;
    }

    public void setClientIp(String clientIp) {
        this.clientIp = clientIp;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public long getCostMs() {
        return costMs;
    }

    public void setCostMs(long costMs) {
        this.costMs = costMs;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}

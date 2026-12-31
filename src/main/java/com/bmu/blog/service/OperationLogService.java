package com.bmu.blog.service;

import com.bmu.blog.entity.OperationLog;
import com.bmu.blog.repository.OperationLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 系统操作审计日志业务服务
 */
@Service
public class OperationLogService {

    private final OperationLogRepository operationLogRepository;

    public OperationLogService(OperationLogRepository operationLogRepository) {
        this.operationLogRepository = operationLogRepository;
    }

    /**
     * 使用 REQUIRES_NEW 独立事务记录审计日志，确保即使业务事务抛异常回滚，失败审计记录仍能落库保存
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(OperationLog logEntry) {
        if (logEntry.getDetail() != null && logEntry.getDetail().length() > 240) {
            logEntry.setDetail(logEntry.getDetail().substring(0, 240) + "...");
        }
        if (logEntry.getRequestUri() != null && logEntry.getRequestUri().length() > 195) {
            logEntry.setRequestUri(logEntry.getRequestUri().substring(0, 195));
        }
        operationLogRepository.save(logEntry);
    }

    public Page<OperationLog> searchForAdmin(String module, String statusStr, String keyword, int page, int size) {
        Boolean success = parseSuccessFilter(statusStr);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String cleanModule = (module != null && !module.isBlank()) ? module.trim() : null;
        return operationLogRepository.searchLogs(cleanModule, success, cleanKeyword,
                PageRequest.of(Math.max(0, page), size));
    }

    public List<OperationLog> listForExport(String module, String statusStr, String keyword) {
        Boolean success = parseSuccessFilter(statusStr);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        String cleanModule = (module != null && !module.isBlank()) ? module.trim() : null;
        return operationLogRepository.listForExport(cleanModule, success, cleanKeyword);
    }

    public List<String> listDistinctModules() {
        return operationLogRepository.findDistinctModules();
    }

    public long countAll() {
        return operationLogRepository.count();
    }

    public long countFailed() {
        return operationLogRepository.countBySuccess(false);
    }

    private Boolean parseSuccessFilter(String statusStr) {
        if ("SUCCESS".equalsIgnoreCase(statusStr)) {
            return Boolean.TRUE;
        }
        if ("FAIL".equalsIgnoreCase(statusStr)) {
            return Boolean.FALSE;
        }
        return null;
    }
}

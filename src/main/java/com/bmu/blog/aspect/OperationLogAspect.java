package com.bmu.blog.aspect;

import com.bmu.blog.annotation.LogOperation;
import com.bmu.blog.dto.ApiResponse;
import com.bmu.blog.dto.RegisterRequest;
import com.bmu.blog.entity.OperationLog;
import com.bmu.blog.security.CustomUserDetails;
import com.bmu.blog.service.OperationLogService;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.event.InteractiveAuthenticationSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 基于 Spring AOP 的无侵入操作审计切面
 * 自动拦截 @LogOperation 标注的方法与交互式登录事件，记录操作人、角色、客户端 IP、接口耗时与执行状态
 */
@Aspect
@Component
public class OperationLogAspect {

    private static final Logger log = LoggerFactory.getLogger(OperationLogAspect.class);

    private final OperationLogService operationLogService;

    public OperationLogAspect(OperationLogService operationLogService) {
        this.operationLogService = operationLogService;
    }

    @Around("@annotation(logOperation)")
    public Object aroundOperation(ProceedingJoinPoint joinPoint, LogOperation logOperation) throws Throwable {
        long startNanos = System.nanoTime();
        boolean success = true;
        String detail = "操作执行成功";

        try {
            Object result = joinPoint.proceed();
            if (result instanceof ResponseEntity<?> responseEntity) {
                if (!responseEntity.getStatusCode().is2xxSuccessful()) {
                    success = false;
                }
                if (responseEntity.getBody() instanceof ApiResponse<?> apiBody) {
                    success = success && apiBody.isSuccess();
                    if (apiBody.getMessage() != null && !apiBody.getMessage().isBlank()) {
                        detail = apiBody.getMessage();
                    }
                }
            } else if (result instanceof ApiResponse<?> apiResponse) {
                success = apiResponse.isSuccess();
                if (apiResponse.getMessage() != null && !apiResponse.getMessage().isBlank()) {
                    detail = apiResponse.getMessage();
                }
            } else if (result instanceof String viewName && !viewName.startsWith("redirect:")) {
                HttpServletRequest req = currentRequest();
                if (req != null && "POST".equalsIgnoreCase(req.getMethod())) {
                    success = false;
                    detail = "表单校验未通过，返回视图: " + viewName;
                }
            }
            return result;
        } catch (Throwable ex) {
            success = false;
            detail = ex.getClass().getSimpleName() + ": " + (ex.getMessage() != null ? ex.getMessage() : "执行异常");
            throw ex;
        } finally {
            long costMs = Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
            saveAuditRecord(joinPoint.getArgs(), logOperation.module(), logOperation.action(), success, costMs, detail);
        }
    }

    /**
     * 监听 Spring Security 表单登录成功事件并写入审计日志
     */
    @EventListener
    public void onInteractiveLoginSuccess(InteractiveAuthenticationSuccessEvent event) {
        try {
            Authentication auth = event.getAuthentication();
            OperationLog entry = new OperationLog();
            entry.setOperator(resolveUsername(auth, null));
            entry.setOperatorRole(resolveRole(auth));
            entry.setModule("用户认证");
            entry.setAction("账号登录系统");

            HttpServletRequest request = currentRequest();
            entry.setRequestMethod(request != null ? request.getMethod() : "POST");
            entry.setRequestUri(request != null ? request.getRequestURI() : "/login");
            entry.setClientIp(extractClientIp(request));
            entry.setSuccess(true);
            entry.setCostMs(0L);
            entry.setDetail("通过 Spring Security 认证登录成功");
            operationLogService.record(entry);
        } catch (Exception ex) {
            log.warn("记录登录审计日志失败: {}", ex.getMessage());
        }
    }

    private void saveAuditRecord(Object[] args, String module, String action,
                                 boolean success, long costMs, String detail) {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            HttpServletRequest request = currentRequest();

            OperationLog entry = new OperationLog();
            entry.setOperator(resolveUsername(auth, args));
            entry.setOperatorRole(resolveRole(auth));
            entry.setModule(module);
            entry.setAction(action);
            entry.setRequestMethod(request != null ? request.getMethod() : "SYSTEM");
            entry.setRequestUri(request != null ? request.getRequestURI() : "-");
            entry.setClientIp(extractClientIp(request));
            entry.setSuccess(success);
            entry.setCostMs(costMs);
            entry.setDetail(detail);

            operationLogService.record(entry);
        } catch (Exception ex) {
            log.warn("记录操作审计日志异常: {}", ex.getMessage());
        }
    }

    private String resolveUsername(Authentication auth, Object[] args) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            if (auth.getPrincipal() instanceof CustomUserDetails cud) {
                return cud.getUsername();
            }
            if (auth.getName() != null && !auth.getName().isBlank()) {
                return auth.getName();
            }
        }
        // 未登录游客执行注册时，尝试从注册表单提取注册账号名以便追溯
        if (args != null) {
            for (Object arg : args) {
                if (arg instanceof RegisterRequest reg
                        && reg.getUsername() != null && !reg.getUsername().isBlank()) {
                    return reg.getUsername().trim();
                }
            }
        }
        return "guest";
    }

    private String resolveRole(Authentication auth) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            if (auth.getPrincipal() instanceof CustomUserDetails cud) {
                return cud.getRoleName();
            }
            for (GrantedAuthority authority : auth.getAuthorities()) {
                if ("ROLE_ADMIN".equals(authority.getAuthority())) {
                    return "ADMIN";
                }
            }
            return "USER";
        }
        return "GUEST";
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            return servletAttrs.getRequest();
        }
        return null;
    }

    private String extractClientIp(HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank() && !"unknown".equalsIgnoreCase(xff)) {
            int commaIdx = xff.indexOf(',');
            return (commaIdx > 0 ? xff.substring(0, commaIdx) : xff).trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank() && !"unknown".equalsIgnoreCase(realIp)) {
            return realIp.trim();
        }
        String remoteAddr = request.getRemoteAddr();
        return (remoteAddr == null || remoteAddr.isBlank()) ? "127.0.0.1" : remoteAddr;
    }
}

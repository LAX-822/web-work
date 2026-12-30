package com.bmu.blog.controller;

import com.bmu.blog.dto.ApiResponse;
import com.bmu.blog.dto.CategoryCountDto;
import com.bmu.blog.entity.User;
import com.bmu.blog.service.CategoryService;
import com.bmu.blog.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * 全局视图公共属性注入与统一异常处理器
 */
@ControllerAdvice
public class GlobalControllerAdvice {

    private final UserService userService;
    private final CategoryService categoryService;

    @Value("${blog.site-name:云栖技术博客}")
    private String siteName;

    @Value("${blog.site-subtitle:记录代码、思考与成长的个人知识空间}")
    private String siteSubtitle;

    public GlobalControllerAdvice(UserService userService, CategoryService categoryService) {
        this.userService = userService;
        this.categoryService = categoryService;
    }

    @ModelAttribute("currentUser")
    public User populateCurrentUser(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return userService.findByUsername(authentication.getName()).orElse(null);
    }

    @ModelAttribute("navCategories")
    public List<CategoryCountDto> populateNavCategories() {
        return categoryService.listWithPublishedCounts();
    }

    @ModelAttribute("siteName")
    public String populateSiteName() {
        return siteName;
    }

    @ModelAttribute("siteSubtitle")
    public String populateSiteSubtitle() {
        return siteSubtitle;
    }

    @ExceptionHandler(NoSuchElementException.class)
    public Object handleNotFound(NoSuchElementException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.fail(ex.getMessage()));
        }
        model.addAttribute("errorTitle", "404 - 资源未找到");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/404";
    }

    @ExceptionHandler(SecurityException.class)
    public Object handleForbidden(SecurityException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiResponse.fail(ex.getMessage()));
        }
        model.addAttribute("errorTitle", "403 - 访问受限");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/403";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public Object handleBadRequest(IllegalArgumentException ex, HttpServletRequest request, Model model) {
        if (isApiRequest(request)) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(ex.getMessage()));
        }
        model.addAttribute("errorTitle", "请求参数提示");
        model.addAttribute("errorMessage", ex.getMessage());
        return "error/404";
    }

    private boolean isApiRequest(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.startsWith("/api/");
    }
}

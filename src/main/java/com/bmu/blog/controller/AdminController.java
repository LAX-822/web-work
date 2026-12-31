package com.bmu.blog.controller;

import com.bmu.blog.annotation.LogOperation;
import com.bmu.blog.entity.Article;
import com.bmu.blog.entity.OperationLog;
import com.bmu.blog.entity.Tag;
import com.bmu.blog.entity.User;
import com.bmu.blog.service.*;
import com.bmu.blog.util.CsvUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 后台系统管理员专属管理控制器 (/admin/**)
 * 受 Spring Security 保护，仅 ROLE_ADMIN 角色可访问
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final DateTimeFormatter CSV_TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final DashboardService dashboardService;
    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CommentService commentService;
    private final UserService userService;
    private final AnnouncementService announcementService;
    private final OperationLogService operationLogService;

    public AdminController(DashboardService dashboardService,
                           ArticleService articleService,
                           CategoryService categoryService,
                           TagService tagService,
                           CommentService commentService,
                           UserService userService,
                           AnnouncementService announcementService,
                           OperationLogService operationLogService) {
        this.dashboardService = dashboardService;
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.commentService = commentService;
        this.userService = userService;
        this.announcementService = announcementService;
        this.operationLogService = operationLogService;
    }

    /**
     * 后台数据概览与可视化图表仪表盘
     */
    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.getOverviewStats());
        model.addAttribute("recentComments", commentService.listRecentApproved());
        model.addAttribute("totalAuditLogs", operationLogService.countAll());
        model.addAttribute("adminTab", "dashboard");
        return "admin/dashboard";
    }

    // ==================== 1. 文章管理与 CSV 导出 ====================

    @GetMapping("/articles")
    public String articles(@RequestParam(required = false) String status,
                           @RequestParam(required = false) String keyword,
                           @RequestParam(defaultValue = "0") int page,
                           Model model) {
        model.addAttribute("articlePage", articleService.searchForAdmin(status, keyword, page, 10));
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("adminTab", "articles");
        return "admin/articles";
    }

    /**
     * 按当前筛选条件导出全站文章数据 CSV 报表（含 UTF-8 BOM 头，兼容 Excel 直接打开）
     */
    @GetMapping("/articles/export")
    @LogOperation(module = "数据报表", action = "导出文章数据CSV报表")
    public ResponseEntity<byte[]> exportArticlesCsv(@RequestParam(required = false) String status,
                                                    @RequestParam(required = false) String keyword) {
        List<Article> articles = articleService.listForAdminExport(status, keyword);
        List<String> headers = List.of(
                "文章ID", "文章标题", "作者账号", "作者昵称", "所属专栏",
                "技术标签", "发布状态", "是否置顶", "阅读量", "点赞量", "创建时间", "最后更新时间"
        );

        List<List<Object>> rows = new ArrayList<>(articles.size());
        for (Article a : articles) {
            String tagNames = a.getTags().stream()
                    .map(Tag::getName)
                    .collect(Collectors.joining(" / "));
            rows.add(List.of(
                    a.getId(),
                    a.getTitle(),
                    a.getAuthor() != null ? a.getAuthor().getUsername() : "-",
                    a.getAuthor() != null ? a.getAuthor().getNickname() : "-",
                    a.getCategory() != null ? a.getCategory().getName() : "未分类",
                    tagNames.isEmpty() ? "-" : tagNames,
                    a.getStatus().getLabel(),
                    a.isPinned() ? "是" : "否",
                    a.getViewCount(),
                    a.getLikeCount(),
                    a.getCreatedAt() != null ? a.getCreatedAt().format(CSV_TIME_FMT) : "",
                    a.getUpdatedAt() != null ? a.getUpdatedAt().format(CSV_TIME_FMT) : ""
            ));
        }

        byte[] csvBytes = CsvUtils.buildCsvBytes(headers, rows);
        String filename = "articles-report-" + LocalDate.now().format(FILE_DATE_FMT) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }

    @PostMapping("/articles/{id}/toggle-pin")
    @LogOperation(module = "文章管理", action = "切换文章置顶状态")
    public String togglePin(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        boolean pinned = articleService.togglePin(id);
        redirectAttributes.addFlashAttribute("toastMessage", pinned ? "文章已设为置顶" : "已取消文章置顶");
        return "redirect:/admin/articles";
    }

    @PostMapping("/articles/{id}/toggle-status")
    @LogOperation(module = "文章管理", action = "切换文章发布状态")
    public String toggleArticleStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        var newStatus = articleService.toggleStatus(id);
        redirectAttributes.addFlashAttribute("toastMessage", "文章状态已切换为：" + newStatus.getLabel());
        return "redirect:/admin/articles";
    }

    @PostMapping("/articles/{id}/delete")
    @LogOperation(module = "文章管理", action = "管理员彻底删除文章")
    public String deleteArticle(@PathVariable Long id,
                                @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                RedirectAttributes redirectAttributes) {
        articleService.deleteArticle(id, currentUser);
        redirectAttributes.addFlashAttribute("toastMessage", "文章及关联评论已彻底删除");
        return "redirect:/admin/articles";
    }

    // ==================== 2. 分类管理 ====================

    @GetMapping("/categories")
    public String categories(Model model) {
        model.addAttribute("categories", categoryService.listWithAllCounts());
        model.addAttribute("adminTab", "categories");
        return "admin/categories";
    }

    @PostMapping("/categories/save")
    @LogOperation(module = "分类管理", action = "新增或更新专栏分类")
    public String saveCategory(@RequestParam(required = false) Long id,
                               @RequestParam String name,
                               @RequestParam(required = false) String description,
                               @RequestParam(required = false) String icon,
                               @RequestParam(defaultValue = "0") Integer sortOrder,
                               RedirectAttributes redirectAttributes) {
        try {
            categoryService.saveOrUpdate(id, name, description, icon, sortOrder);
            redirectAttributes.addFlashAttribute("toastMessage", id != null ? "分类信息已更新" : "新分类创建成功");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorToast", ex.getMessage());
        }
        return "redirect:/admin/categories";
    }

    @PostMapping("/categories/{id}/delete")
    @LogOperation(module = "分类管理", action = "删除专栏分类")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        categoryService.deleteCategory(id);
        redirectAttributes.addFlashAttribute("toastMessage", "分类已删除（原关联文章已自动解除分类绑定）");
        return "redirect:/admin/categories";
    }

    // ==================== 3. 标签管理 ====================

    @GetMapping("/tags")
    public String tags(Model model) {
        model.addAttribute("tags", tagService.listAll());
        model.addAttribute("adminTab", "tags");
        return "admin/tags";
    }

    @PostMapping("/tags/save")
    @LogOperation(module = "标签管理", action = "新增或更新技术标签")
    public String saveTag(@RequestParam(required = false) Long id,
                          @RequestParam String name,
                          @RequestParam(defaultValue = "#4f46e5") String color,
                          RedirectAttributes redirectAttributes) {
        try {
            tagService.saveOrUpdate(id, name, color);
            redirectAttributes.addFlashAttribute("toastMessage", id != null ? "标签已更新" : "新标签已创建");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorToast", ex.getMessage());
        }
        return "redirect:/admin/tags";
    }

    @PostMapping("/tags/{id}/delete")
    @LogOperation(module = "标签管理", action = "删除技术标签")
    public String deleteTag(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        tagService.deleteTag(id);
        redirectAttributes.addFlashAttribute("toastMessage", "标签已删除");
        return "redirect:/admin/tags";
    }

    // ==================== 4. 评论管理 ====================

    @GetMapping("/comments")
    public String comments(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("commentPage", commentService.listAllForAdmin(page, 10));
        model.addAttribute("adminTab", "comments");
        return "admin/comments";
    }

    @PostMapping("/comments/{id}/toggle")
    @LogOperation(module = "评论管理", action = "切换评论公开显示状态")
    public String toggleComment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        boolean approved = commentService.toggleApprove(id);
        redirectAttributes.addFlashAttribute("toastMessage", approved ? "评论已恢复公开显示" : "评论已设为隐藏");
        return "redirect:/admin/comments";
    }

    @PostMapping("/comments/{id}/delete")
    @LogOperation(module = "评论管理", action = "管理员删除评论")
    public String deleteComment(@PathVariable Long id,
                                @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                RedirectAttributes redirectAttributes) {
        commentService.deleteComment(id, currentUser);
        redirectAttributes.addFlashAttribute("toastMessage", "评论已删除");
        return "redirect:/admin/comments";
    }

    // ==================== 5. 用户管理 ====================

    @GetMapping("/users")
    public String users(@RequestParam(required = false) String keyword, Model model) {
        model.addAttribute("users", userService.listUsersForAdmin(keyword));
        model.addAttribute("keyword", keyword);
        model.addAttribute("adminTab", "users");
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle-status")
    @LogOperation(module = "用户管理", action = "冻结或恢复用户账号")
    public String toggleUserStatus(@PathVariable Long id,
                                   @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                   RedirectAttributes redirectAttributes) {
        try {
            User updated = userService.toggleUserStatus(id, currentUser.getUsername());
            redirectAttributes.addFlashAttribute("toastMessage",
                    updated.isEnabled() ? "已恢复用户 [" + updated.getNickname() + "] 的登录权限"
                            : "已冻结用户 [" + updated.getNickname() + "] 的账号");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorToast", ex.getMessage());
        }
        return "redirect:/admin/users";
    }

    // ==================== 6. 公告管理 ====================

    @GetMapping("/announcements")
    public String announcements(Model model) {
        model.addAttribute("announcements", announcementService.listAll());
        model.addAttribute("adminTab", "announcements");
        return "admin/announcements";
    }

    @PostMapping("/announcements/save")
    @LogOperation(module = "公告管理", action = "新增或更新站点公告")
    public String saveAnnouncement(@RequestParam(required = false) Long id,
                                   @RequestParam String title,
                                   @RequestParam String content,
                                   @RequestParam(defaultValue = "true") boolean published,
                                   RedirectAttributes redirectAttributes) {
        try {
            announcementService.saveOrUpdate(id, title, content, published);
            redirectAttributes.addFlashAttribute("toastMessage", "公告保存成功");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorToast", ex.getMessage());
        }
        return "redirect:/admin/announcements";
    }

    @PostMapping("/announcements/{id}/toggle")
    @LogOperation(module = "公告管理", action = "切换站点公告展示状态")
    public String toggleAnnouncement(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.togglePublished(id);
        redirectAttributes.addFlashAttribute("toastMessage", "公告展示状态已切换");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/announcements/{id}/delete")
    @LogOperation(module = "公告管理", action = "删除站点公告")
    public String deleteAnnouncement(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.delete(id);
        redirectAttributes.addFlashAttribute("toastMessage", "公告已删除");
        return "redirect:/admin/announcements";
    }

    // ==================== 7. AOP 操作审计日志与 CSV 导出 ====================

    @GetMapping("/logs")
    public String operationLogs(@RequestParam(required = false) String module,
                                @RequestParam(required = false) String status,
                                @RequestParam(required = false) String keyword,
                                @RequestParam(defaultValue = "0") int page,
                                Model model) {
        model.addAttribute("logPage", operationLogService.searchForAdmin(module, status, keyword, page, 12));
        model.addAttribute("modules", operationLogService.listDistinctModules());
        model.addAttribute("totalLogs", operationLogService.countAll());
        model.addAttribute("failedLogs", operationLogService.countFailed());
        model.addAttribute("module", module);
        model.addAttribute("status", status);
        model.addAttribute("keyword", keyword);
        model.addAttribute("adminTab", "logs");
        return "admin/logs";
    }

    /**
     * 按当前筛选条件导出系统操作审计日志 CSV 报表
     */
    @GetMapping("/logs/export")
    @LogOperation(module = "数据报表", action = "导出操作审计日志CSV报表")
    public ResponseEntity<byte[]> exportOperationLogsCsv(@RequestParam(required = false) String module,
                                                         @RequestParam(required = false) String status,
                                                         @RequestParam(required = false) String keyword) {
        List<OperationLog> logs = operationLogService.listForExport(module, status, keyword);
        List<String> headers = List.of(
                "日志ID", "操作时间", "操作人账号", "角色", "业务模块",
                "操作动作", "HTTP方法", "请求路径", "客户端IP", "执行状态", "耗时(ms)", "详情说明"
        );

        List<List<Object>> rows = new ArrayList<>(logs.size());
        for (OperationLog l : logs) {
            rows.add(List.of(
                    l.getId(),
                    l.getCreatedAt() != null ? l.getCreatedAt().format(CSV_TIME_FMT) : "",
                    l.getOperator(),
                    l.getOperatorRole(),
                    l.getModule(),
                    l.getAction(),
                    l.getRequestMethod(),
                    l.getRequestUri(),
                    l.getClientIp() != null ? l.getClientIp() : "-",
                    l.isSuccess() ? "成功" : "失败",
                    l.getCostMs(),
                    l.getDetail() != null ? l.getDetail() : ""
            ));
        }

        byte[] csvBytes = CsvUtils.buildCsvBytes(headers, rows);
        String filename = "operation-logs-" + LocalDate.now().format(FILE_DATE_FMT) + ".csv";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }
}

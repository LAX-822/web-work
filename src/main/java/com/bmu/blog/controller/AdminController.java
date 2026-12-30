package com.bmu.blog.controller;

import com.bmu.blog.entity.User;
import com.bmu.blog.service.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 后台系统管理员专属管理控制器 (/admin/**)
 * 受 Spring Security 保护，仅 ROLE_ADMIN 角色可访问
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final DashboardService dashboardService;
    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CommentService commentService;
    private final UserService userService;
    private final AnnouncementService announcementService;

    public AdminController(DashboardService dashboardService,
                           ArticleService articleService,
                           CategoryService categoryService,
                           TagService tagService,
                           CommentService commentService,
                           UserService userService,
                           AnnouncementService announcementService) {
        this.dashboardService = dashboardService;
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.commentService = commentService;
        this.userService = userService;
        this.announcementService = announcementService;
    }

    /**
     * 后台数据概览与可视化图表仪表盘
     */
    @GetMapping({"", "/"})
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.getOverviewStats());
        model.addAttribute("recentComments", commentService.listRecentApproved());
        model.addAttribute("adminTab", "dashboard");
        return "admin/dashboard";
    }

    // ==================== 1. 文章管理 ====================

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

    @PostMapping("/articles/{id}/toggle-pin")
    public String togglePin(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        boolean pinned = articleService.togglePin(id);
        redirectAttributes.addFlashAttribute("toastMessage", pinned ? "文章已设为置顶" : "已取消文章置顶");
        return "redirect:/admin/articles";
    }

    @PostMapping("/articles/{id}/toggle-status")
    public String toggleArticleStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        var newStatus = articleService.toggleStatus(id);
        redirectAttributes.addFlashAttribute("toastMessage", "文章状态已切换为：" + newStatus.getLabel());
        return "redirect:/admin/articles";
    }

    @PostMapping("/articles/{id}/delete")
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
    public String toggleComment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        boolean approved = commentService.toggleApprove(id);
        redirectAttributes.addFlashAttribute("toastMessage", approved ? "评论已恢复公开显示" : "评论已设为隐藏");
        return "redirect:/admin/comments";
    }

    @PostMapping("/comments/{id}/delete")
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
    public String toggleAnnouncement(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.togglePublished(id);
        redirectAttributes.addFlashAttribute("toastMessage", "公告展示状态已切换");
        return "redirect:/admin/announcements";
    }

    @PostMapping("/announcements/{id}/delete")
    public String deleteAnnouncement(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        announcementService.delete(id);
        redirectAttributes.addFlashAttribute("toastMessage", "公告已删除");
        return "redirect:/admin/announcements";
    }
}

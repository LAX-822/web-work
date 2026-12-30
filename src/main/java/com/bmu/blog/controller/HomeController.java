package com.bmu.blog.controller;

import com.bmu.blog.entity.*;
import com.bmu.blog.service.*;
import com.bmu.blog.util.MarkdownUtils;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 前台公开博客浏览控制器（首页、分类、标签、详情、归档、关于）
 */
@Controller
public class HomeController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CommentService commentService;
    private final AnnouncementService announcementService;
    private final DashboardService dashboardService;

    public HomeController(ArticleService articleService,
                          CategoryService categoryService,
                          TagService tagService,
                          CommentService commentService,
                          AnnouncementService announcementService,
                          DashboardService dashboardService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.commentService = commentService;
        this.announcementService = announcementService;
        this.dashboardService = dashboardService;
    }

    /**
     * 博客首页（支持关键词全文搜索与分页）
     */
    @GetMapping("/")
    public String index(@RequestParam(required = false) String keyword,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "6") int size,
                        Model model) {
        Page<Article> articlePage = articleService.listPublished(keyword, page, size);
        model.addAttribute("articlePage", articlePage);
        model.addAttribute("keyword", keyword);
        populateSidebar(model);
        model.addAttribute("activeMenu", "home");
        return "index";
    }

    /**
     * 按分类筛选文章列表
     */
    @GetMapping("/category/{id}")
    public String byCategory(@PathVariable Long id,
                             @RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "6") int size,
                             Model model) {
        Category category = categoryService.getById(id);
        Page<Article> articlePage = articleService.listPublishedByCategory(id, page, size);
        model.addAttribute("currentCategory", category);
        model.addAttribute("articlePage", articlePage);
        populateSidebar(model);
        model.addAttribute("activeMenu", "category-" + id);
        return "index";
    }

    /**
     * 按标签筛选文章列表
     */
    @GetMapping("/tag/{id}")
    public String byTag(@PathVariable Long id,
                        @RequestParam(defaultValue = "0") int page,
                        @RequestParam(defaultValue = "6") int size,
                        Model model) {
        Tag tag = tagService.getById(id);
        Page<Article> articlePage = articleService.listPublishedByTag(id, page, size);
        model.addAttribute("currentTag", tag);
        model.addAttribute("articlePage", articlePage);
        populateSidebar(model);
        model.addAttribute("activeMenu", "tag");
        return "index";
    }

    /**
     * 文章阅读详情页（含 Markdown 正文渲染与二级评论树）
     */
    @GetMapping("/article/{id}")
    public String articleDetail(@PathVariable Long id,
                                @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                Model model) {
        Article article = articleService.viewArticle(id, currentUser);
        String articleHtml = MarkdownUtils.renderHtml(article.getContent());
        boolean canEdit = currentUser != null &&
                (currentUser.getRole() == Role.ADMIN || article.getAuthor().getId().equals(currentUser.getId()));

        model.addAttribute("article", article);
        model.addAttribute("articleHtml", articleHtml);
        model.addAttribute("canEdit", canEdit);
        model.addAttribute("comments", commentService.listNestedCommentsForArticle(id, currentUser));
        model.addAttribute("commentCount", commentService.countApprovedByArticle(id));
        populateSidebar(model);
        return "article-detail";
    }

    /**
     * 时间轴文章归档页
     */
    @GetMapping("/archives")
    public String archives(Model model) {
        model.addAttribute("archivesMap", articleService.getArchivesByMonth());
        model.addAttribute("stats", dashboardService.getOverviewStats());
        model.addAttribute("activeMenu", "archives");
        return "archives";
    }

    /**
     * 关于本站与系统架构说明页
     */
    @GetMapping("/about")
    public String about(Model model) {
        model.addAttribute("stats", dashboardService.getOverviewStats());
        model.addAttribute("activeMenu", "about");
        return "about";
    }

    @GetMapping("/error/403")
    public String accessDenied(Model model) {
        model.addAttribute("errorTitle", "403 - 权限不足");
        model.addAttribute("errorMessage", "抱歉，您当前登录的账号没有访问该管理页面的权限。");
        return "error/403";
    }

    private void populateSidebar(Model model) {
        model.addAttribute("hotArticles", articleService.listHotArticles());
        model.addAttribute("tags", tagService.listAll());
        model.addAttribute("announcements", announcementService.listPublished());
        model.addAttribute("recentComments", commentService.listRecentApproved());
        model.addAttribute("stats", dashboardService.getOverviewStats());
    }
}

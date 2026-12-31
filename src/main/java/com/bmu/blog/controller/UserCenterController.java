package com.bmu.blog.controller;

import com.bmu.blog.annotation.LogOperation;
import com.bmu.blog.dto.ArticleFormRequest;
import com.bmu.blog.dto.ProfileUpdateRequest;
import com.bmu.blog.entity.*;
import com.bmu.blog.service.ArticleService;
import com.bmu.blog.service.CategoryService;
import com.bmu.blog.service.CommentService;
import com.bmu.blog.service.TagService;
import com.bmu.blog.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.stream.Collectors;

/**
 * 登录用户个人创作中心与资料设置控制器
 */
@Controller
@RequestMapping("/user")
public class UserCenterController {

    private final ArticleService articleService;
    private final CategoryService categoryService;
    private final TagService tagService;
    private final CommentService commentService;
    private final UserService userService;

    public UserCenterController(ArticleService articleService,
                                CategoryService categoryService,
                                TagService tagService,
                                CommentService commentService,
                                UserService userService) {
        this.articleService = articleService;
        this.categoryService = categoryService;
        this.tagService = tagService;
        this.commentService = commentService;
        this.userService = userService;
    }

    /**
     * 个人创作工作台（管理我的文章与我的评论）
     */
    @GetMapping("/dashboard")
    public String userDashboard(@ModelAttribute(name = "currentUser", binding = false) User currentUser, Model model) {
        model.addAttribute("myArticles", articleService.listByAuthor(currentUser.getId()));
        model.addAttribute("myComments", commentService.listByAuthor(currentUser.getId()));
        model.addAttribute("activeMenu", "user-dashboard");
        return "user/dashboard";
    }

    /**
     * 进入新建文章编辑器
     */
    @GetMapping("/article/new")
    public String newArticle(Model model) {
        model.addAttribute("articleForm", new ArticleFormRequest());
        model.addAttribute("categories", categoryService.listAll());
        model.addAttribute("allTags", tagService.listAll());
        model.addAttribute("isEdit", false);
        return "user/article-editor";
    }

    /**
     * 进入编辑已有文章页面
     */
    @GetMapping("/article/edit/{id}")
    public String editArticle(@PathVariable Long id,
                              @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                              Model model) {
        Article article = articleService.getById(id);
        boolean allowed = currentUser.getRole() == Role.ADMIN
                || article.getAuthor().getId().equals(currentUser.getId());
        if (!allowed) {
            throw new SecurityException("您没有权限编辑该文章");
        }

        ArticleFormRequest form = new ArticleFormRequest();
        form.setId(article.getId());
        form.setTitle(article.getTitle());
        form.setSummary(article.getSummary());
        form.setContent(article.getContent());
        form.setCoverImage(article.getCoverImage());
        if (article.getCategory() != null) {
            form.setCategoryId(article.getCategory().getId());
        }
        form.setTagIds(article.getTags().stream().map(Tag::getId).collect(Collectors.toList()));
        form.setStatus(article.getStatus().name());
        form.setAllowComment(article.isAllowComment());
        form.setPinned(article.isPinned());

        model.addAttribute("articleForm", form);
        model.addAttribute("categories", categoryService.listAll());
        model.addAttribute("allTags", tagService.listAll());
        model.addAttribute("isEdit", true);
        return "user/article-editor";
    }

    /**
     * 提交保存文章（发布或存草稿）
     */
    @PostMapping("/article/save")
    @LogOperation(module = "文章创作", action = "保存或发布文章")
    public String saveArticle(@Valid @ModelAttribute("articleForm") ArticleFormRequest articleForm,
                              BindingResult bindingResult,
                              @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (!currentUser.isEnabled()) {
            throw new SecurityException("您的账号已被冻结，无法发布或修改文章");
        }
        if (bindingResult.hasErrors()) {
            model.addAttribute("categories", categoryService.listAll());
            model.addAttribute("allTags", tagService.listAll());
            model.addAttribute("isEdit", articleForm.getId() != null);
            return "user/article-editor";
        }
        Article saved = articleService.saveOrUpdateArticle(articleForm, currentUser);
        if (saved.getStatus() == ArticleStatus.DRAFT) {
            redirectAttributes.addFlashAttribute("toastMessage", "文章已保存至草稿箱");
            return "redirect:/user/dashboard";
        }
        redirectAttributes.addFlashAttribute("toastMessage", "文章发布成功！");
        return "redirect:/article/" + saved.getId();
    }

    /**
     * 删除自己的文章
     */
    @PostMapping("/article/delete/{id}")
    @LogOperation(module = "文章创作", action = "作者删除文章")
    public String deleteMyArticle(@PathVariable Long id,
                                  @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                  RedirectAttributes redirectAttributes) {
        articleService.deleteArticle(id, currentUser);
        redirectAttributes.addFlashAttribute("toastMessage", "文章已成功删除");
        return "redirect:/user/dashboard";
    }

    /**
     * 个人资料与安全设置页面
     */
    @GetMapping("/profile")
    public String profilePage(@ModelAttribute(name = "currentUser", binding = false) User currentUser, Model model) {
        ProfileUpdateRequest form = new ProfileUpdateRequest();
        form.setNickname(currentUser.getNickname());
        form.setEmail(currentUser.getEmail());
        form.setBio(currentUser.getBio());
        form.setAvatar(currentUser.getAvatar());
        model.addAttribute("profileForm", form);
        return "user/profile";
    }

    @PostMapping("/profile")
    @LogOperation(module = "个人中心", action = "更新个人资料")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateRequest profileForm,
                                BindingResult bindingResult,
                                @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "user/profile";
        }
        try {
            userService.updateProfile(currentUser.getId(), profileForm);
            redirectAttributes.addFlashAttribute("toastMessage", "个人资料已更新");
            return "redirect:/user/profile";
        } catch (IllegalArgumentException ex) {
            model.addAttribute("profileError", ex.getMessage());
            return "user/profile";
        }
    }

    @PostMapping("/password")
    @LogOperation(module = "个人中心", action = "修改登录密码")
    public String updatePassword(@RequestParam String oldPassword,
                                 @RequestParam String newPassword,
                                 @RequestParam String confirmPassword,
                                 @ModelAttribute(name = "currentUser", binding = false) User currentUser,
                                 RedirectAttributes redirectAttributes) {
        try {
            userService.changePassword(currentUser.getId(), oldPassword, newPassword, confirmPassword);
            redirectAttributes.addFlashAttribute("toastMessage", "密码修改成功，下次登录请使用新密码");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorToast", ex.getMessage());
        }
        return "redirect:/user/profile";
    }
}

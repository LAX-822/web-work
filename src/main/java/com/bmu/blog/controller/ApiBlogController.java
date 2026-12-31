package com.bmu.blog.controller;

import com.bmu.blog.annotation.LogOperation;
import com.bmu.blog.dto.ApiResponse;
import com.bmu.blog.dto.CommentCreateRequest;
import com.bmu.blog.dto.CommentViewDto;
import com.bmu.blog.dto.DashboardStatsDto;
import com.bmu.blog.entity.User;
import com.bmu.blog.service.ArticleService;
import com.bmu.blog.service.CommentService;
import com.bmu.blog.service.DashboardService;
import com.bmu.blog.service.UserService;
import com.bmu.blog.util.MarkdownUtils;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Ajax 异步交互与 REST 数据接口控制器
 * 提供用户名实时查重、Markdown 实时预览、文章点赞、无刷新评论回复、图片上传及统计图表数据
 */
@RestController
@RequestMapping("/api")
public class ApiBlogController {

    private static final Set<String> ALLOWED_IMAGE_EXT = Set.of(".png", ".jpg", ".jpeg", ".gif", ".webp");

    private final UserService userService;
    private final ArticleService articleService;
    private final CommentService commentService;
    private final DashboardService dashboardService;

    @Value("${blog.upload-dir:./uploads}")
    private String uploadDir;

    public ApiBlogController(UserService userService,
                             ArticleService articleService,
                             CommentService commentService,
                             DashboardService dashboardService) {
        this.userService = userService;
        this.articleService = articleService;
        this.commentService = commentService;
        this.dashboardService = dashboardService;
    }

    /**
     * 注册页 Ajax 实时检测用户名是否可用
     */
    @GetMapping("/auth/check-username")
    public ApiResponse<Map<String, Object>> checkUsername(@RequestParam String username) {
        if (username == null || !username.trim().matches("^[a-zA-Z0-9_]{3,20}$")) {
            return ApiResponse.fail("用户名需为3~20位字母、数字或下划线");
        }
        boolean taken = userService.isUsernameTaken(username);
        return ApiResponse.ok(
                taken ? "该用户名已被占用" : "用户名可用",
                Map.of("available", !taken)
        );
    }

    /**
     * 编辑器 Ajax 实时渲染 Markdown 预览
     */
    @PostMapping("/markdown/preview")
    public ApiResponse<String> previewMarkdown(@RequestBody Map<String, String> payload) {
        String content = payload != null ? payload.getOrDefault("content", "") : "";
        return ApiResponse.ok(MarkdownUtils.renderHtml(content));
    }

    /**
     * 文章详情页 Ajax 无刷新点赞（基于 HttpSession 防止同一会话重复刷赞）
     */
    @PostMapping("/articles/{id}/like")
    @LogOperation(module = "读者互动", action = "点赞技术文章")
    @SuppressWarnings("unchecked")
    public ApiResponse<Integer> likeArticle(@PathVariable Long id, HttpSession session) {
        Set<Long> likedIds = (Set<Long>) session.getAttribute("LIKED_ARTICLES");
        if (likedIds == null) {
            likedIds = new HashSet<>();
        }
        if (likedIds.contains(id)) {
            return ApiResponse.fail("您已经赞过这篇文章啦");
        }
        int latestCount = articleService.likeArticle(id);
        likedIds.add(id);
        session.setAttribute("LIKED_ARTICLES", likedIds);
        return ApiResponse.ok("感谢点赞支持！", latestCount);
    }

    /**
     * Ajax 发表评论或楼中楼回复（含 Bean Validation 校验）
     */
    @PostMapping("/comments")
    @LogOperation(module = "评论互动", action = "发表评论或楼中楼回复")
    public ResponseEntity<ApiResponse<CommentViewDto>> postComment(
            @Valid @RequestBody CommentCreateRequest req,
            BindingResult bindingResult,
            @ModelAttribute(name = "currentUser", binding = false) User currentUser) {

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.fail("请先登录后再发表评论"));
        }
        if (!currentUser.isEnabled()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.fail("您的账号已被冻结，暂时无法发表评论"));
        }
        if (bindingResult.hasErrors()) {
            String msg = bindingResult.getAllErrors().stream()
                    .findFirst()
                    .map(DefaultMessageSourceResolvable::getDefaultMessage)
                    .orElse("评论内容格式有误");
            return ResponseEntity.badRequest().body(ApiResponse.fail(msg));
        }
        CommentViewDto created = commentService.createComment(req, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("评论发表成功", created));
    }

    /**
     * Ajax 无刷新删除评论
     */
    @DeleteMapping("/comments/{id}")
    @LogOperation(module = "评论互动", action = "删除个人评论")
    public ResponseEntity<ApiResponse<Void>> deleteComment(
            @PathVariable Long id,
            @ModelAttribute(name = "currentUser", binding = false) User currentUser) {

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.fail("请先登录"));
        }
        commentService.deleteComment(id, currentUser);
        return ResponseEntity.ok(ApiResponse.ok("评论已删除", null));
    }

    /**
     * Ajax 上传封面图或用户头像
     */
    @PostMapping("/upload")
    @LogOperation(module = "文件服务", action = "上传图片资源")
    public ResponseEntity<ApiResponse<String>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @ModelAttribute(name = "currentUser", binding = false) User currentUser) throws IOException {

        if (currentUser == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.fail("请先登录后上传图片"));
        }
        if (!currentUser.isEnabled()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.fail("您的账号已被冻结，无法上传文件"));
        }
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(ApiResponse.fail("请选择要上传的图片文件"));
        }

        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.')).toLowerCase();
        }
        if (!ALLOWED_IMAGE_EXT.contains(ext)) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.fail("仅支持上传 PNG、JPG、GIF 或 WEBP 格式图片"));
        }

        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(dir);

        String savedName = UUID.randomUUID().toString().replace("-", "") + ext;
        Path target = dir.resolve(savedName);
        file.transferTo(target.toFile());

        return ResponseEntity.ok(ApiResponse.ok("图片上传成功", "/uploads/" + savedName));
    }

    /**
     * 后台仪表盘可视化图表统计 JSON 接口
     */
    @GetMapping("/admin/stats")
    public ApiResponse<DashboardStatsDto> adminStats() {
        return ApiResponse.ok(dashboardService.getOverviewStats());
    }
}

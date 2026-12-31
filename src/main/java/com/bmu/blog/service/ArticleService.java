package com.bmu.blog.service;

import com.bmu.blog.dto.ArticleFormRequest;
import com.bmu.blog.entity.*;
import com.bmu.blog.repository.ArticleRepository;
import com.bmu.blog.repository.CategoryRepository;
import com.bmu.blog.repository.CommentRepository;
import com.bmu.blog.repository.TagRepository;
import com.bmu.blog.util.MarkdownUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 博客文章核心业务逻辑服务
 */
@Service
public class ArticleService {

    private static final DateTimeFormatter ARCHIVE_MONTH_FMT = DateTimeFormatter.ofPattern("yyyy 年 MM 月");

    private final ArticleRepository articleRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final CommentRepository commentRepository;

    public ArticleService(ArticleRepository articleRepository,
                          CategoryRepository categoryRepository,
                          TagRepository tagRepository,
                          CommentRepository commentRepository) {
        this.articleRepository = articleRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.commentRepository = commentRepository;
    }

    public Page<Article> listPublished(String keyword, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), size);
        if (keyword != null && !keyword.isBlank()) {
            return articleRepository.searchPublished(ArticleStatus.PUBLISHED, keyword.trim(), pageable);
        }
        return articleRepository.findByStatusOrderByPinnedDescCreatedAtDesc(ArticleStatus.PUBLISHED, pageable);
    }

    public Page<Article> listPublishedByCategory(Long categoryId, int page, int size) {
        return articleRepository.findByStatusAndCategoryIdOrderByPinnedDescCreatedAtDesc(
                ArticleStatus.PUBLISHED, categoryId, PageRequest.of(Math.max(0, page), size));
    }

    public Page<Article> listPublishedByTag(Long tagId, int page, int size) {
        return articleRepository.findPublishedByTagId(
                ArticleStatus.PUBLISHED, tagId, PageRequest.of(Math.max(0, page), size));
    }

    public List<Article> listHotArticles() {
        return articleRepository.findTop5ByStatusOrderByViewCountDescCreatedAtDesc(ArticleStatus.PUBLISHED);
    }

    /**
     * 按年月分组归档所有已发布文章（用于时间轴归档页）
     */
    public Map<String, List<Article>> getArchivesByMonth() {
        List<Article> all = articleRepository.findByStatusOrderByCreatedAtDesc(ArticleStatus.PUBLISHED);
        Map<String, List<Article>> grouped = new LinkedHashMap<>();
        for (Article article : all) {
            String key = article.getCreatedAt().format(ARCHIVE_MONTH_FMT);
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(article);
        }
        return grouped;
    }

    public Article getById(Long id) {
        return articleRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("请求的文章不存在或已被删除"));
    }

    /**
     * 查看文章详情并自增阅读量（草稿仅作者本人或管理员可预览）
     */
    @Transactional
    public Article viewArticle(Long id, User currentUser) {
        Article article = getById(id);
        if (article.getStatus() == ArticleStatus.DRAFT) {
            boolean allowed = currentUser != null &&
                    (currentUser.getRole() == Role.ADMIN || article.getAuthor().getId().equals(currentUser.getId()));
            if (!allowed) {
                throw new SecurityException("该文章尚在草稿箱中，暂未公开");
            }
        } else {
            article.setViewCount(article.getViewCount() + 1);
            articleRepository.save(article);
        }
        return article;
    }

    public List<Article> listByAuthor(Long authorId) {
        return articleRepository.findByAuthorIdOrderByCreatedAtDesc(authorId);
    }

    public Page<Article> searchForAdmin(String statusStr, String keyword, int page, int size) {
        ArticleStatus status = parseStatusOrNull(statusStr);
        return articleRepository.searchForAdmin(status, keyword, PageRequest.of(Math.max(0, page), size));
    }

    /**
     * 按筛选条件查询文章完整数据（预抓取作者、分类与标签集合，供后台 CSV 报表导出）
     */
    @Transactional(readOnly = true)
    public List<Article> listForAdminExport(String statusStr, String keyword) {
        ArticleStatus status = parseStatusOrNull(statusStr);
        String cleanKeyword = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
        return articleRepository.listForAdminExport(status, cleanKeyword);
    }

    private ArticleStatus parseStatusOrNull(String statusStr) {
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                return ArticleStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }
        return null;
    }

    /**
     * 新增或编辑保存文章
     */
    @Transactional
    public Article saveOrUpdateArticle(ArticleFormRequest req, User currentUser) {
        Article article;
        if (req.getId() != null) {
            article = getById(req.getId());
            boolean isOwner = article.getAuthor().getId().equals(currentUser.getId());
            boolean isAdmin = currentUser.getRole() == Role.ADMIN;
            if (!isOwner && !isAdmin) {
                throw new SecurityException("您没有权限编辑该文章");
            }
        } else {
            article = new Article();
            article.setAuthor(currentUser);
        }

        article.setTitle(req.getTitle().trim());
        article.setContent(req.getContent());

        String summary = req.getSummary();
        if (summary == null || summary.isBlank()) {
            summary = MarkdownUtils.extractSummary(req.getContent(), 140);
        } else {
            summary = summary.trim();
        }
        article.setSummary(summary);
        article.setCoverImage((req.getCoverImage() != null && !req.getCoverImage().isBlank())
                ? req.getCoverImage().trim() : null);

        if (req.getCategoryId() != null) {
            Category category = categoryRepository.findById(req.getCategoryId()).orElse(null);
            article.setCategory(category);
        } else {
            article.setCategory(null);
        }

        Set<Tag> tagSet = new LinkedHashSet<>();
        if (req.getTagIds() != null && !req.getTagIds().isEmpty()) {
            tagSet.addAll(tagRepository.findAllById(req.getTagIds()));
        }
        article.setTags(tagSet);

        ArticleStatus status = "DRAFT".equalsIgnoreCase(req.getStatus())
                ? ArticleStatus.DRAFT : ArticleStatus.PUBLISHED;
        article.setStatus(status);
        article.setAllowComment(req.isAllowComment());

        // 仅管理员可修改置顶状态
        if (currentUser.getRole() == Role.ADMIN) {
            article.setPinned(req.isPinned());
        }

        return articleRepository.save(article);
    }

    /**
     * Ajax 文章点赞
     */
    @Transactional
    public int likeArticle(Long articleId) {
        Article article = getById(articleId);
        article.setLikeCount(article.getLikeCount() + 1);
        articleRepository.save(article);
        return article.getLikeCount();
    }

    @Transactional
    public boolean togglePin(Long articleId) {
        Article article = getById(articleId);
        article.setPinned(!article.isPinned());
        articleRepository.save(article);
        return article.isPinned();
    }

    @Transactional
    public ArticleStatus toggleStatus(Long articleId) {
        Article article = getById(articleId);
        article.setStatus(article.getStatus() == ArticleStatus.PUBLISHED
                ? ArticleStatus.DRAFT : ArticleStatus.PUBLISHED);
        articleRepository.save(article);
        return article.getStatus();
    }

    /**
     * 安全删除文章（同时清理关联的评论记录）
     */
    @Transactional
    public void deleteArticle(Long articleId, User currentUser) {
        Article article = getById(articleId);
        boolean isOwner = article.getAuthor().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new SecurityException("您没有权限删除该文章");
        }
        List<Comment> comments = commentRepository.findByArticleIdOrderByCreatedAtAsc(articleId);
        // 先解除评论间的父子引用并立即刷入数据库，再统一删除，避免 MySQL InnoDB 自关联外键约束冲突
        for (Comment c : comments) {
            c.setParent(null);
        }
        commentRepository.saveAllAndFlush(comments);
        commentRepository.deleteAllInBatch(comments);
        article.getTags().clear();
        articleRepository.saveAndFlush(article);
        articleRepository.delete(article);
    }
}

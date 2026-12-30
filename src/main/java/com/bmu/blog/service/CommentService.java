package com.bmu.blog.service;

import com.bmu.blog.dto.CommentCreateRequest;
import com.bmu.blog.dto.CommentViewDto;
import com.bmu.blog.entity.*;
import com.bmu.blog.repository.ArticleRepository;
import com.bmu.blog.repository.CommentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 文章评论与楼中楼回复业务逻辑服务
 */
@Service
public class CommentService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CommentRepository commentRepository;
    private final ArticleRepository articleRepository;

    public CommentService(CommentRepository commentRepository, ArticleRepository articleRepository) {
        this.commentRepository = commentRepository;
        this.articleRepository = articleRepository;
    }

    /**
     * 查询指定文章下所有已通过审核的评论并组装为二级树形结构
     */
    public List<CommentViewDto> listNestedCommentsForArticle(Long articleId, User currentUser) {
        List<Comment> flat = commentRepository.findByArticleIdAndApprovedTrueOrderByCreatedAtAsc(articleId);
        Map<Long, CommentViewDto> rootMap = new LinkedHashMap<>();
        List<CommentViewDto> roots = new ArrayList<>();

        for (Comment c : flat) {
            CommentViewDto dto = toViewDto(c, currentUser);
            if (c.getParent() == null) {
                rootMap.put(c.getId(), dto);
                roots.add(dto);
            } else {
                // 向上归拢到顶级父评论，构成清爽的二级回复列表
                Comment rootParent = c.getParent();
                while (rootParent.getParent() != null) {
                    rootParent = rootParent.getParent();
                }
                CommentViewDto rootDto = rootMap.get(rootParent.getId());
                if (rootDto != null) {
                    rootDto.getReplies().add(dto);
                } else {
                    roots.add(dto);
                }
            }
        }
        return roots;
    }

    public long countApprovedByArticle(Long articleId) {
        return commentRepository.countByArticleIdAndApprovedTrue(articleId);
    }

    public List<Comment> listByAuthor(Long userId) {
        return commentRepository.findByAuthorIdOrderByCreatedAtDesc(userId);
    }

    public List<Comment> listRecentApproved() {
        return commentRepository.findTop6ByApprovedTrueOrderByCreatedAtDesc();
    }

    public Page<Comment> listAllForAdmin(int page, int size) {
        return commentRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), size));
    }

    /**
     * Ajax 发表新评论或回复
     */
    @Transactional
    public CommentViewDto createComment(CommentCreateRequest req, User currentUser) {
        Article article = articleRepository.findById(req.getArticleId())
                .orElseThrow(() -> new IllegalArgumentException("评论的文章不存在"));
        if (!article.isAllowComment()) {
            throw new IllegalArgumentException("该文章已关闭评论功能");
        }
        if (article.getStatus() != ArticleStatus.PUBLISHED && currentUser.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("无法对未发布的草稿发表评论");
        }

        Comment comment = new Comment();
        comment.setArticle(article);
        comment.setAuthor(currentUser);
        comment.setContent(req.getContent().trim());
        comment.setApproved(true);

        if (req.getParentId() != null) {
            Comment parent = commentRepository.findById(req.getParentId())
                    .orElseThrow(() -> new IllegalArgumentException("回复的原评论不存在"));
            if (!parent.getArticle().getId().equals(article.getId())) {
                throw new IllegalArgumentException("回复目标与当前文章不匹配");
            }
            comment.setParent(parent);
        }

        Comment saved = commentRepository.save(comment);
        return toViewDto(saved, currentUser);
    }

    /**
     * 删除评论（评论者本人、文章作者或管理员可操作，级联删除子回复）
     */
    @Transactional
    public void deleteComment(Long commentId, User currentUser) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在或已被删除"));

        boolean canDelete = currentUser.getRole() == Role.ADMIN
                || comment.getAuthor().getId().equals(currentUser.getId())
                || comment.getArticle().getAuthor().getId().equals(currentUser.getId());

        if (!canDelete) {
            throw new SecurityException("您没有权限删除该条评论");
        }
        deleteRecursively(comment);
    }

    private void deleteRecursively(Comment comment) {
        List<Comment> children = commentRepository.findByParentId(comment.getId());
        for (Comment child : children) {
            deleteRecursively(child);
        }
        commentRepository.delete(comment);
    }

    @Transactional
    public boolean toggleApprove(Long commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));
        comment.setApproved(!comment.isApproved());
        commentRepository.save(comment);
        return comment.isApproved();
    }

    public CommentViewDto toViewDto(Comment comment, User currentUser) {
        CommentViewDto dto = new CommentViewDto();
        dto.setId(comment.getId());
        dto.setContent(comment.getContent());
        dto.setAuthorNickname(comment.getAuthor().getNickname());
        dto.setAuthorInitial(comment.getAuthor().getDisplayInitial());
        dto.setAuthorAvatar(comment.getAuthor().getAvatar());
        dto.setAuthorRole(comment.getAuthor().getRole().name());
        if (comment.getParent() != null) {
            dto.setReplyToNickname(comment.getParent().getAuthor().getNickname());
            Comment root = comment.getParent();
            while (root.getParent() != null) {
                root = root.getParent();
            }
            dto.setRootParentId(root.getId());
        }
        dto.setCreatedAtText(comment.getCreatedAt() != null
                ? comment.getCreatedAt().format(TIME_FMT) : "刚刚");

        boolean canDelete = currentUser != null && (
                currentUser.getRole() == Role.ADMIN
                        || comment.getAuthor().getId().equals(currentUser.getId())
                        || comment.getArticle().getAuthor().getId().equals(currentUser.getId())
        );
        dto.setCanDelete(canDelete);
        return dto;
    }
}

package com.bmu.blog.repository;

import com.bmu.blog.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 文章评论数据访问接口
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByArticleIdAndApprovedTrueOrderByCreatedAtAsc(Long articleId);

    long countByArticleIdAndApprovedTrue(Long articleId);

    List<Comment> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    List<Comment> findTop6ByApprovedTrueOrderByCreatedAtDesc();

    Page<Comment> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Comment> findByParentId(Long parentId);

    List<Comment> findByArticleIdOrderByCreatedAtAsc(Long articleId);
}

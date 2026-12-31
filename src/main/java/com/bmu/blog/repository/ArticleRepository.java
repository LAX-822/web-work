package com.bmu.blog.repository;

import com.bmu.blog.entity.Article;
import com.bmu.blog.entity.ArticleStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/**
 * 博客文章数据访问接口
 */
public interface ArticleRepository extends JpaRepository<Article, Long> {

    Page<Article> findByStatusOrderByPinnedDescCreatedAtDesc(ArticleStatus status, Pageable pageable);

    @Query("SELECT a FROM Article a WHERE a.status = :status AND (" +
            "LOWER(a.title) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
            "LOWER(a.summary) LIKE LOWER(CONCAT('%', :kw, '%')) OR " +
            "LOWER(a.content) LIKE LOWER(CONCAT('%', :kw, '%'))" +
            ") ORDER BY a.pinned DESC, a.createdAt DESC")
    Page<Article> searchPublished(@Param("status") ArticleStatus status,
                                  @Param("kw") String keyword,
                                  Pageable pageable);

    Page<Article> findByStatusAndCategoryIdOrderByPinnedDescCreatedAtDesc(
            ArticleStatus status, Long categoryId, Pageable pageable);

    @Query("SELECT a FROM Article a JOIN a.tags t WHERE a.status = :status AND t.id = :tagId " +
            "ORDER BY a.pinned DESC, a.createdAt DESC")
    Page<Article> findPublishedByTagId(@Param("status") ArticleStatus status,
                                       @Param("tagId") Long tagId,
                                       Pageable pageable);

    List<Article> findTop5ByStatusOrderByViewCountDescCreatedAtDesc(ArticleStatus status);

    List<Article> findByStatusOrderByCreatedAtDesc(ArticleStatus status);

    List<Article> findByAuthorIdOrderByCreatedAtDesc(Long authorId);

    @Query("SELECT a FROM Article a WHERE (:status IS NULL OR a.status = :status) AND " +
            "(:kw IS NULL OR :kw = '' OR LOWER(a.title) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
            "ORDER BY a.pinned DESC, a.createdAt DESC")
    Page<Article> searchForAdmin(@Param("status") ArticleStatus status,
                                 @Param("kw") String keyword,
                                 Pageable pageable);

    @Query("SELECT DISTINCT a FROM Article a " +
            "LEFT JOIN FETCH a.author " +
            "LEFT JOIN FETCH a.category " +
            "LEFT JOIN FETCH a.tags " +
            "WHERE (:status IS NULL OR a.status = :status) AND " +
            "(:kw IS NULL OR :kw = '' OR LOWER(a.title) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
            "ORDER BY a.pinned DESC, a.createdAt DESC")
    List<Article> listForAdminExport(@Param("status") ArticleStatus status,
                                     @Param("kw") String keyword);

    long countByStatus(ArticleStatus status);

    long countByCategoryId(Long categoryId);

    long countByCategoryIdAndStatus(Long categoryId, ArticleStatus status);

    @Query("SELECT COALESCE(SUM(a.viewCount), 0) FROM Article a")
    long sumTotalViews();

    @Query("SELECT COALESCE(SUM(a.likeCount), 0) FROM Article a")
    long sumTotalLikes();

    List<Article> findByCategoryId(Long categoryId);

    @Query("SELECT a FROM Article a JOIN a.tags t WHERE t.id = :tagId")
    List<Article> findAllByTagId(@Param("tagId") Long tagId);
}

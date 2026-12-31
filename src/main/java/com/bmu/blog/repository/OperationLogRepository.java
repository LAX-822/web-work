package com.bmu.blog.repository;

import com.bmu.blog.entity.OperationLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 系统操作审计日志数据访问接口
 */
public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {

    @Query("SELECT l FROM OperationLog l " +
            "WHERE (:module IS NULL OR :module = '' OR l.module = :module) " +
            "AND (:success IS NULL OR l.success = :success) " +
            "AND (:kw IS NULL OR :kw = '' " +
            "     OR LOWER(l.operator) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "     OR LOWER(l.action) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "     OR LOWER(l.requestUri) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
            "ORDER BY l.createdAt DESC, l.id DESC")
    Page<OperationLog> searchLogs(@Param("module") String module,
                                  @Param("success") Boolean success,
                                  @Param("kw") String keyword,
                                  Pageable pageable);

    @Query("SELECT l FROM OperationLog l " +
            "WHERE (:module IS NULL OR :module = '' OR l.module = :module) " +
            "AND (:success IS NULL OR l.success = :success) " +
            "AND (:kw IS NULL OR :kw = '' " +
            "     OR LOWER(l.operator) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "     OR LOWER(l.action) LIKE LOWER(CONCAT('%', :kw, '%')) " +
            "     OR LOWER(l.requestUri) LIKE LOWER(CONCAT('%', :kw, '%'))) " +
            "ORDER BY l.createdAt DESC, l.id DESC")
    List<OperationLog> listForExport(@Param("module") String module,
                                     @Param("success") Boolean success,
                                     @Param("kw") String keyword);

    @Query("SELECT DISTINCT l.module FROM OperationLog l ORDER BY l.module ASC")
    List<String> findDistinctModules();

    long countBySuccess(boolean success);
}

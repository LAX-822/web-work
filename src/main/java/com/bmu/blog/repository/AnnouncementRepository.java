package com.bmu.blog.repository;

import com.bmu.blog.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/**
 * 系统公告数据访问接口
 */
public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    List<Announcement> findByPublishedTrueOrderByCreatedAtDesc();

    List<Announcement> findAllByOrderByCreatedAtDesc();
}

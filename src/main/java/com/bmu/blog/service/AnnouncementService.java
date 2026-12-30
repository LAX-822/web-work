package com.bmu.blog.service;

import com.bmu.blog.entity.Announcement;
import com.bmu.blog.repository.AnnouncementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 站点公告管理服务
 */
@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository) {
        this.announcementRepository = announcementRepository;
    }

    public List<Announcement> listPublished() {
        return announcementRepository.findByPublishedTrueOrderByCreatedAtDesc();
    }

    public List<Announcement> listAll() {
        return announcementRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public Announcement saveOrUpdate(Long id, String title, String content, boolean published) {
        if (title == null || title.isBlank() || content == null || content.isBlank()) {
            throw new IllegalArgumentException("公告标题和内容均不能为空");
        }
        Announcement ann = (id != null)
                ? announcementRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("公告不存在"))
                : new Announcement();
        ann.setTitle(title.trim());
        ann.setContent(content.trim());
        ann.setPublished(published);
        return announcementRepository.save(ann);
    }

    @Transactional
    public void togglePublished(Long id) {
        Announcement ann = announcementRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("公告不存在"));
        ann.setPublished(!ann.isPublished());
        announcementRepository.save(ann);
    }

    @Transactional
    public void delete(Long id) {
        announcementRepository.deleteById(id);
    }
}

package com.bmu.blog.service;

import com.bmu.blog.dto.CategoryCountDto;
import com.bmu.blog.dto.DashboardStatsDto;
import com.bmu.blog.entity.Article;
import com.bmu.blog.entity.ArticleStatus;
import com.bmu.blog.repository.*;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * 后台可视化仪表盘聚合统计服务
 */
@Service
public class DashboardService {

    private final ArticleRepository articleRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final TagRepository tagRepository;
    private final CategoryService categoryService;

    public DashboardService(ArticleRepository articleRepository,
                            CommentRepository commentRepository,
                            UserRepository userRepository,
                            TagRepository tagRepository,
                            CategoryService categoryService) {
        this.articleRepository = articleRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
        this.tagRepository = tagRepository;
        this.categoryService = categoryService;
    }

    public DashboardStatsDto getOverviewStats() {
        DashboardStatsDto dto = new DashboardStatsDto();
        dto.setTotalArticles(articleRepository.count());
        dto.setPublishedArticles(articleRepository.countByStatus(ArticleStatus.PUBLISHED));
        dto.setDraftArticles(articleRepository.countByStatus(ArticleStatus.DRAFT));
        dto.setTotalComments(commentRepository.count());
        dto.setTotalUsers(userRepository.count());
        dto.setTotalTags(tagRepository.count());
        dto.setTotalViews(articleRepository.sumTotalViews());
        dto.setTotalLikes(articleRepository.sumTotalLikes());

        List<CategoryCountDto> categories = categoryService.listWithAllCounts();
        dto.setTotalCategories(categories.size());

        List<Map<String, Object>> catList = new ArrayList<>();
        for (CategoryCountDto c : categories) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", c.getName());
            item.put("count", c.getArticleCount());
            catList.add(item);
        }
        dto.setCategoryStats(catList);

        List<Article> top = articleRepository.findTop5ByStatusOrderByViewCountDescCreatedAtDesc(ArticleStatus.PUBLISHED);
        List<Map<String, Object>> topList = new ArrayList<>();
        for (Article a : top) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", a.getId());
            item.put("title", a.getTitle());
            item.put("views", a.getViewCount());
            item.put("likes", a.getLikeCount());
            topList.add(item);
        }
        dto.setTopArticles(topList);

        return dto;
    }
}

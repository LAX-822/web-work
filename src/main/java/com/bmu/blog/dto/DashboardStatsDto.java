package com.bmu.blog.dto;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 后台管理仪表盘统计数据 DTO
 */
public class DashboardStatsDto {

    private long totalArticles;
    private long publishedArticles;
    private long draftArticles;
    private long totalComments;
    private long totalUsers;
    private long totalCategories;
    private long totalTags;
    private long totalViews;
    private long totalLikes;
    private List<Map<String, Object>> categoryStats = new ArrayList<>();
    private List<Map<String, Object>> topArticles = new ArrayList<>();

    public long getTotalArticles() {
        return totalArticles;
    }

    public void setTotalArticles(long totalArticles) {
        this.totalArticles = totalArticles;
    }

    public long getPublishedArticles() {
        return publishedArticles;
    }

    public void setPublishedArticles(long publishedArticles) {
        this.publishedArticles = publishedArticles;
    }

    public long getDraftArticles() {
        return draftArticles;
    }

    public void setDraftArticles(long draftArticles) {
        this.draftArticles = draftArticles;
    }

    public long getTotalComments() {
        return totalComments;
    }

    public void setTotalComments(long totalComments) {
        this.totalComments = totalComments;
    }

    public long getTotalUsers() {
        return totalUsers;
    }

    public void setTotalUsers(long totalUsers) {
        this.totalUsers = totalUsers;
    }

    public long getTotalCategories() {
        return totalCategories;
    }

    public void setTotalCategories(long totalCategories) {
        this.totalCategories = totalCategories;
    }

    public long getTotalTags() {
        return totalTags;
    }

    public void setTotalTags(long totalTags) {
        this.totalTags = totalTags;
    }

    public long getTotalViews() {
        return totalViews;
    }

    public void setTotalViews(long totalViews) {
        this.totalViews = totalViews;
    }

    public long getTotalLikes() {
        return totalLikes;
    }

    public void setTotalLikes(long totalLikes) {
        this.totalLikes = totalLikes;
    }

    public List<Map<String, Object>> getCategoryStats() {
        return categoryStats;
    }

    public void setCategoryStats(List<Map<String, Object>> categoryStats) {
        this.categoryStats = categoryStats;
    }

    public List<Map<String, Object>> getTopArticles() {
        return topArticles;
    }

    public void setTopArticles(List<Map<String, Object>> topArticles) {
        this.topArticles = topArticles;
    }
}

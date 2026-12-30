package com.bmu.blog.entity;

/**
 * 文章发布状态枚举
 */
public enum ArticleStatus {
    PUBLISHED("已发布"),
    DRAFT("草稿");

    private final String label;

    ArticleStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

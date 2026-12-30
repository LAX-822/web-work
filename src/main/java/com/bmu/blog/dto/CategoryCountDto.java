package com.bmu.blog.dto;

import com.bmu.blog.entity.Category;

/**
 * 带文章数量统计的分类视图对象
 */
public class CategoryCountDto {

    private Long id;
    private String name;
    private String description;
    private String icon;
    private Integer sortOrder;
    private long articleCount;

    public CategoryCountDto() {
    }

    public CategoryCountDto(Category category, long articleCount) {
        this.id = category.getId();
        this.name = category.getName();
        this.description = category.getDescription();
        this.icon = category.getIcon();
        this.sortOrder = category.getSortOrder();
        this.articleCount = articleCount;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public long getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(long articleCount) {
        this.articleCount = articleCount;
    }
}

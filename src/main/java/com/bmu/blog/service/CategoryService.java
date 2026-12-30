package com.bmu.blog.service;

import com.bmu.blog.dto.CategoryCountDto;
import com.bmu.blog.entity.Article;
import com.bmu.blog.entity.ArticleStatus;
import com.bmu.blog.entity.Category;
import com.bmu.blog.repository.ArticleRepository;
import com.bmu.blog.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 文章分类业务逻辑服务
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ArticleRepository articleRepository;

    public CategoryService(CategoryRepository categoryRepository, ArticleRepository articleRepository) {
        this.categoryRepository = categoryRepository;
        this.articleRepository = articleRepository;
    }

    public List<Category> listAll() {
        return categoryRepository.findAllByOrderBySortOrderAscIdAsc();
    }

    public Category getById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("分类不存在"));
    }

    /**
     * 获取每个分类及其已发布文章数量（用于前台导航和侧边栏）
     */
    public List<CategoryCountDto> listWithPublishedCounts() {
        return listAll().stream()
                .map(c -> new CategoryCountDto(
                        c,
                        articleRepository.countByCategoryIdAndStatus(c.getId(), ArticleStatus.PUBLISHED)
                ))
                .collect(Collectors.toList());
    }

    /**
     * 获取每个分类及全部文章数量（用于后台管理）
     */
    public List<CategoryCountDto> listWithAllCounts() {
        return listAll().stream()
                .map(c -> new CategoryCountDto(c, articleRepository.countByCategoryId(c.getId())))
                .collect(Collectors.toList());
    }

    @Transactional
    public Category saveOrUpdate(Long id, String name, String description, String icon, Integer sortOrder) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("分类名称不能为空");
        }
        String cleanName = name.trim();
        Category category;
        if (id != null) {
            if (categoryRepository.existsByNameAndIdNot(cleanName, id)) {
                throw new IllegalArgumentException("分类名称已存在");
            }
            category = getById(id);
        } else {
            if (categoryRepository.existsByName(cleanName)) {
                throw new IllegalArgumentException("分类名称已存在");
            }
            category = new Category();
        }
        category.setName(cleanName);
        category.setDescription(description != null ? description.trim() : "");
        category.setIcon((icon != null && !icon.isBlank()) ? icon.trim() : "folder");
        category.setSortOrder(sortOrder != null ? sortOrder : 0);
        return categoryRepository.save(category);
    }

    @Transactional
    public void deleteCategory(Long id) {
        Category category = getById(id);
        List<Article> linkedArticles = articleRepository.findByCategoryId(id);
        for (Article article : linkedArticles) {
            article.setCategory(null);
        }
        articleRepository.saveAll(linkedArticles);
        categoryRepository.delete(category);
    }
}

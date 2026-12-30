package com.bmu.blog.service;

import com.bmu.blog.entity.Article;
import com.bmu.blog.entity.Tag;
import com.bmu.blog.repository.ArticleRepository;
import com.bmu.blog.repository.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 文章标签业务逻辑服务
 */
@Service
public class TagService {

    private final TagRepository tagRepository;
    private final ArticleRepository articleRepository;

    public TagService(TagRepository tagRepository, ArticleRepository articleRepository) {
        this.tagRepository = tagRepository;
        this.articleRepository = articleRepository;
    }

    public List<Tag> listAll() {
        return tagRepository.findAllByOrderByIdAsc();
    }

    public Tag getById(Long id) {
        return tagRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("标签不存在"));
    }

    @Transactional
    public Tag saveOrUpdate(Long id, String name, String color) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("标签名称不能为空");
        }
        String cleanName = name.trim();
        Tag tag;
        if (id != null) {
            if (tagRepository.existsByNameAndIdNot(cleanName, id)) {
                throw new IllegalArgumentException("标签名称已存在");
            }
            tag = getById(id);
        } else {
            if (tagRepository.existsByName(cleanName)) {
                throw new IllegalArgumentException("标签名称已存在");
            }
            tag = new Tag();
        }
        tag.setName(cleanName);
        tag.setColor((color != null && !color.isBlank()) ? color.trim() : "#4f46e5");
        return tagRepository.save(tag);
    }

    @Transactional
    public void deleteTag(Long id) {
        Tag tag = getById(id);
        List<Article> articles = articleRepository.findAllByTagId(id);
        for (Article article : articles) {
            article.getTags().remove(tag);
        }
        articleRepository.saveAll(articles);
        tagRepository.delete(tag);
    }
}

-- =====================================================================
-- 《Web系统开发》课程设计 - 个人博客系统 MySQL 8.0 数据库建表脚本
-- 数据库名: personal_blog
-- 字符集: utf8mb4
-- =====================================================================

CREATE DATABASE IF NOT EXISTS `personal_blog`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE `personal_blog`;

-- 1. 系统用户表 (sys_user)
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户主键ID',
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '登录用户名',
    `password` VARCHAR(120) NOT NULL COMMENT 'BCrypt加密密码',
    `nickname` VARCHAR(50) NOT NULL COMMENT '显示昵称',
    `email` VARCHAR(100) NOT NULL UNIQUE COMMENT '电子邮箱',
    `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    `bio` VARCHAR(300) DEFAULT NULL COMMENT '个人简介',
    `role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '角色: ADMIN-管理员, USER-普通用户',
    `enabled` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '账号状态: 1-正常, 0-冻结',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 2. 文章分类表 (blog_category)
CREATE TABLE IF NOT EXISTS `blog_category` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '分类主键ID',
    `name` VARCHAR(50) NOT NULL UNIQUE COMMENT '分类名称',
    `description` VARCHAR(200) DEFAULT NULL COMMENT '分类描述',
    `icon` VARCHAR(30) DEFAULT 'folder' COMMENT '分类图标标识',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序权重（越小越靠前）',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章分类表';

-- 3. 文章标签表 (blog_tag)
CREATE TABLE IF NOT EXISTS `blog_tag` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '标签主键ID',
    `name` VARCHAR(40) NOT NULL UNIQUE COMMENT '标签名称',
    `color` VARCHAR(20) NOT NULL DEFAULT '#4f46e5' COMMENT '标签主题色',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章标签表';

-- 4. 博客文章表 (blog_article)
CREATE TABLE IF NOT EXISTS `blog_article` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '文章主键ID',
    `title` VARCHAR(150) NOT NULL COMMENT '文章标题',
    `summary` VARCHAR(350) NOT NULL COMMENT '文章摘要',
    `content` LONGTEXT NOT NULL COMMENT 'Markdown正文内容',
    `cover_image` VARCHAR(255) DEFAULT NULL COMMENT '封面图片URL',
    `status` VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '状态: PUBLISHED-已发布, DRAFT-草稿',
    `pinned` TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶: 1-置顶, 0-普通',
    `allow_comment` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否开启评论: 1-开启, 0-关闭',
    `view_count` INT NOT NULL DEFAULT 0 COMMENT '阅读次数',
    `like_count` INT NOT NULL DEFAULT 0 COMMENT '点赞次数',
    `author_id` BIGINT NOT NULL COMMENT '作者用户ID',
    `category_id` BIGINT DEFAULT NULL COMMENT '所属分类ID',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    CONSTRAINT `fk_article_author` FOREIGN KEY (`author_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_article_category` FOREIGN KEY (`category_id`) REFERENCES `blog_category` (`id`) ON DELETE SET NULL,
    INDEX `idx_article_status_created` (`status`, `pinned`, `created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='博客文章表';

-- 5. 文章-标签多对多关联表 (blog_article_tag)
CREATE TABLE IF NOT EXISTS `blog_article_tag` (
    `article_id` BIGINT NOT NULL COMMENT '文章ID',
    `tag_id` BIGINT NOT NULL COMMENT '标签ID',
    PRIMARY KEY (`article_id`, `tag_id`),
    CONSTRAINT `fk_at_article` FOREIGN KEY (`article_id`) REFERENCES `blog_article` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_at_tag` FOREIGN KEY (`tag_id`) REFERENCES `blog_tag` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章与标签关联表';

-- 6. 文章评论表 (blog_comment)
CREATE TABLE IF NOT EXISTS `blog_comment` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '评论主键ID',
    `content` VARCHAR(600) NOT NULL COMMENT '评论内容',
    `article_id` BIGINT NOT NULL COMMENT '所属文章ID',
    `author_id` BIGINT NOT NULL COMMENT '评论用户ID',
    `parent_id` BIGINT DEFAULT NULL COMMENT '父评论ID（用于回复楼中楼）',
    `approved` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '审核状态: 1-正常显示, 0-隐藏',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
    CONSTRAINT `fk_comment_article` FOREIGN KEY (`article_id`) REFERENCES `blog_article` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_comment_author` FOREIGN KEY (`author_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_comment_parent` FOREIGN KEY (`parent_id`) REFERENCES `blog_comment` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文章评论表';

-- 7. 站点公告表 (sys_announcement)
CREATE TABLE IF NOT EXISTS `sys_announcement` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '公告主键ID',
    `title` VARCHAR(100) NOT NULL COMMENT '公告标题',
    `content` VARCHAR(500) NOT NULL COMMENT '公告内容',
    `published` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '是否展示: 1-展示, 0-下线',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

-- 8. 系统操作审计日志表 (sys_operation_log)
CREATE TABLE IF NOT EXISTS `sys_operation_log` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '日志主键ID',
    `operator` VARCHAR(50) NOT NULL COMMENT '操作人账号(未登录为guest)',
    `operator_role` VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '操作人角色: ADMIN / USER / GUEST',
    `module` VARCHAR(50) NOT NULL COMMENT '所属业务模块',
    `action` VARCHAR(100) NOT NULL COMMENT '具体操作动作描述',
    `request_method` VARCHAR(12) NOT NULL COMMENT 'HTTP请求方法',
    `request_uri` VARCHAR(200) NOT NULL COMMENT '请求URI路径',
    `client_ip` VARCHAR(64) DEFAULT NULL COMMENT '客户端IP地址',
    `success` TINYINT(1) NOT NULL DEFAULT 1 COMMENT '执行状态: 1-成功, 0-失败或拦截',
    `cost_ms` BIGINT NOT NULL DEFAULT 0 COMMENT '接口执行耗时(毫秒)',
    `detail` VARCHAR(255) DEFAULT NULL COMMENT '执行结果或异常摘要',
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作发生时间',
    INDEX `idx_oplog_created` (`created_at`),
    INDEX `idx_oplog_module` (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Spring AOP 系统操作审计日志表';

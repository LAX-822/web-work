# 云栖技术博客系统（《Web系统开发》课程设计）

基于 **Spring Boot 3.2 + Spring MVC + Spring AOP + Spring Data JPA + Spring Security 6 + Thymeleaf** 构建的现代化全栈个人博客与技术社区系统。支持 **Markdown 在线创作与防 XSS 安全渲染**、**Ajax 无刷新点赞与二级楼中楼评论**、**前后端双重表单校验**、**Spring AOP 无侵入操作审计日志** 以及 **管理员可视化图表后台与 CSV 报表导出**。

---

## 一、快速启动指南

### 方式 1：免配置一键启动（默认 H2 本地文件持久化模式，推荐答辩演示）
无需提前安装或启动 MySQL，系统首次运行会自动在 `./data/blogdb` 创建数据库并写入 3 个演示用户、5 个技术专栏、8 个彩色标签、6 篇完整 Markdown 技术博文及楼中楼评论数据：

1. 直接双击项目根目录下的 **`run.bat`**，或在终端执行：
   ```powershell
   mvn spring-boot:run
   ```
2. 浏览器访问：**http://localhost:8080**

### 方式 2：切换为 MySQL 8.0 数据库模式
1. 可先在 MySQL 8.0 中执行 `sql/schema-mysql.sql`（或不手动执行，系统配置了 `createDatabaseIfNotExist=true` 与 `ddl-auto: update` 会自动建库建表并初始化演示数据）；
2. 打开 `src/main/resources/application.yml`，将 `spring.profiles.active` 从 `h2` 改为 `mysql`；
3. 在 `src/main/resources/application-mysql.yml` 中确认你的 MySQL 用户名与密码（默认 `root` / `123456`），启动即可。

### 内置演示账号（默认密码均为 `123456`）
| 角色 | 用户名 | 密码 | 权限说明 |
| --- | --- | --- | --- |
| **系统管理员** | `admin` | `123456` | 拥有前台创作中心 + `/admin` 管理后台全部权限（数据大屏、文章置顶/上下架、分类/标签/评论/用户冻结/公告管理、AOP 操作审计日志、Excel 兼容 CSV 报表导出） |
| **普通创作者** | `linxi` | `123456` | 支持发布/编辑个人 Markdown 文章、上传封面与头像、发表及回复评论 |
| **普通创作者** | `suwan` | `123456` | 支持发布/编辑个人 Markdown 文章、上传封面与头像、发表及回复评论 |

---

## 二、课程设计报告配套设计图（可直接用于报告第三章）

> 高清 2x 分辨率 PNG 配图已生成在 `docs/diagrams/` 目录下，可直接拖入 Word 课程设计报告中：
> - 系统分层架构图：`docs/diagrams/1-system-architecture.png`
> - 数据库 ER 实体关系图：`docs/diagrams/2-database-er.png`
> - 核心领域模型 UML 类图：`docs/diagrams/3-domain-class.png`

### 1. 系统分层架构图
![系统分层架构图](docs/diagrams/1-system-architecture.png)

```mermaid
flowchart TD
    Browser["浏览器客户端 (HTML5 / CSS3 / 原生 Fetch Ajax / SVG 可视化图表)"]
    Security["Spring Security 6 安全过滤器链 (BCrypt 认证 / RBAC 角色授权)"]
    MVC["Spring MVC 控制层 (Home / Auth / UserCenter / Admin / ApiBlogController)"]
    AOP["Spring AOP 环绕审计切面 (@LogOperation / OperationLogAspect)"]
    Service["业务逻辑层 (Article / Comment / Category / Tag / User / Dashboard / OperationLogService)"]
    JPA["数据持久层 (Spring Data JPA Repositories)"]
    DB[("关系型数据库 (MySQL 8.0 / H2)")]

    Browser -->|HTTP 表单 / Ajax JSON| Security
    Security --> MVC
    MVC -.->|AOP 横切拦截| AOP
    AOP --> Service
    MVC --> Service
    Service --> JPA
    JPA --> DB
```

### 2. 数据库 ER 实体关系图
![数据库ER实体关系图](docs/diagrams/2-database-er.png)

```mermaid
erDiagram
    SYS_USER ||--o{ BLOG_ARTICLE : "创作 (1:N)"
    SYS_USER ||--o{ BLOG_COMMENT : "发表 (1:N)"
    BLOG_CATEGORY ||--o{ BLOG_ARTICLE : "归属 (1:N)"
    BLOG_ARTICLE ||--o{ BLOG_COMMENT : "包含 (1:N)"
    BLOG_COMMENT ||--o{ BLOG_COMMENT : "楼中楼回复 (自关联 1:N)"
    BLOG_ARTICLE }o--o{ BLOG_TAG : "标记 (M:N blog_article_tag)"

    SYS_USER {
        bigint id PK
        varchar username UK
        varchar password
        varchar nickname
        varchar email UK
        varchar role
        boolean enabled
    }
    BLOG_CATEGORY {
        bigint id PK
        varchar name UK
        varchar description
        int sort_order
    }
    BLOG_TAG {
        bigint id PK
        varchar name UK
        varchar color
    }
    BLOG_ARTICLE {
        bigint id PK
        varchar title
        varchar summary
        longtext content
        varchar status
        boolean pinned
        int view_count
        int like_count
        bigint author_id FK
        bigint category_id FK
    }
    BLOG_COMMENT {
        bigint id PK
        varchar content
        bigint article_id FK
        bigint author_id FK
        bigint parent_id FK
        boolean approved
    }
    SYS_ANNOUNCEMENT {
        bigint id PK
        varchar title
        varchar content
        boolean published
    }
    SYS_OPERATION_LOG {
        bigint id PK
        varchar operator
        varchar operator_role
        varchar module
        varchar action
        varchar request_uri
        boolean success
        bigint cost_ms
    }
```

### 3. 核心领域模型类图
![核心领域模型类图](docs/diagrams/3-domain-class.png)

```mermaid
classDiagram
    class User {
        +Long id
        +String username
        +String nickname
        +String email
        +Role role
        +boolean enabled
    }
    class Article {
        +Long id
        +String title
        +String summary
        +String content
        +ArticleStatus status
        +boolean pinned
        +int viewCount
        +int likeCount
        +getReadingMinutes() int
    }
    class Category {
        +Long id
        +String name
        +Integer sortOrder
    }
    class Tag {
        +Long id
        +String name
        +String color
    }
    class Comment {
        +Long id
        +String content
        +boolean approved
    }

    User "1" --> "*" Article : author
    Category "1" --> "*" Article : category
    Article "*" --> "*" Tag : tags
    Article "1" --> "*" Comment : article
    User "1" --> "*" Comment : author
    Comment "0..1" --> "*" Comment : parent
```

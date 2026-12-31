package com.bmu.blog.config;

import com.bmu.blog.entity.*;
import com.bmu.blog.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 系统首次启动演示数据自动初始化器
 * 当数据库为空时自动写入管理员与测试用户、分类、标签、精品技术博文及评论数据
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;
    private final ArticleRepository articleRepository;
    private final CommentRepository commentRepository;
    private final AnnouncementRepository announcementRepository;
    private final OperationLogRepository operationLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           CategoryRepository categoryRepository,
                           TagRepository tagRepository,
                           ArticleRepository articleRepository,
                           CommentRepository commentRepository,
                           AnnouncementRepository announcementRepository,
                           OperationLogRepository operationLogRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
        this.articleRepository = articleRepository;
        this.commentRepository = commentRepository;
        this.announcementRepository = announcementRepository;
        this.operationLogRepository = operationLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. 初始化用户（默认密码均为 123456）
        User admin = createUser("admin", "云栖站长", "admin@bmu.edu.cn", Role.ADMIN,
                "全栈开发爱好者，专注 Spring 生态、分布式架构与 Web 工程实践。");
        User linxi = createUser("linxi", "林溪学长", "linxi@bmu.edu.cn", Role.USER,
                "计算机科学与技术专业大三学生，热爱算法与后端技术分享。");
        User suwan = createUser("suwan", "苏晚同学", "suwan@bmu.edu.cn", Role.USER,
                "前端与 UI 交互设计探索者，追求优雅简洁的用户体验。");

        // 2. 初始化分类
        Category catSpring = createCategory("Java 与 Spring 生态", "Spring Boot、Spring MVC、安全认证与企业级开发实践", "server", 1);
        Category catFront = createCategory("前端工程与交互", "HTML5、现代 CSS 布局、Ajax 异步通信与可视化图表", "layout", 2);
        Category catDb = createCategory("数据库与系统架构", "MySQL 索引优化、ER 建模、事务隔离与缓存设计", "database", 3);
        Category catAlgo = createCategory("算法与数据结构", "高频面试算法题解、复杂度分析与核心数据结构归纳", "cpu", 4);
        Category catCampus = createCategory("校园开发随笔", "课程设计心得、Git 协作规范与个人成长记录", "book", 5);

        // 3. 初始化标签
        Tag tBoot = createTag("Spring Boot 3", "#4f46e5");
        Tag tSec = createTag("Spring Security", "#0ea5e9");
        Tag tJpa = createTag("JPA / MySQL", "#10b981");
        Tag tThymeleaf = createTag("Thymeleaf", "#8b5cf6");
        Tag tAjax = createTag("Ajax 交互", "#f59e0b");
        Tag tArch = createTag("系统设计", "#ec4899");
        Tag tAlgo = createTag("算法笔记", "#06b6d4");
        Tag tCourse = createTag("课程设计", "#6366f1");

        // 4. 初始化精品技术文章
        Article a1 = createArticle(
                "基于 Spring Boot 3 与 Thymeleaf 构建现代化全栈个人博客系统",
                "本文深入剖析本博客系统的分层架构设计、数据库 ER 模型、Spring Security 6 权限拦截链以及 Ajax 无刷新评论互动的实现细节。",
                """
                ## 一、项目背景与架构选型

                在现代 Java Web 系统开发中，**Spring Boot 3.x** 凭借自动装配机制与内嵌 Tomcat 容器，大幅简化了传统 SSM 项目的繁琐 XML 配置。本系统采用经典的 **MVC 分层架构**，结合 `Spring Data JPA` 与 `Spring Security 6`，实现了前后台一体化的个人博客与技术社区平台。

                ### 核心技术栈对比

                | 架构层次 | 选用技术 | 核心优势 |
                | --- | --- | --- |
                | 控制表现层 | Spring MVC + Thymeleaf | 天然服务端渲染、SEO 友好、零跨域配置负担 |
                | 业务逻辑层 | Spring IoC + 声明式事务 | 职责解耦清晰，保证多表写操作的原子性 |
                | 数据持久层 | Spring Data JPA + MySQL 8 | 面向对象建模，方法名自动推导查询语句 |
                | 安全控制层 | Spring Security 6 + BCrypt | 细粒度 URL 角色鉴权与单向哈希密码存储 |

                ## 二、Spring Security 6 过滤器链配置示例

                在 Spring Boot 3 中，`WebSecurityConfigurerAdapter` 已被正式移除，推荐直接注册 `SecurityFilterChain` Bean：

                ```java
                @Bean
                public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
                    http.authorizeHttpRequests(auth -> auth
                            .requestMatchers("/", "/article/**", "/css/**", "/js/**").permitAll()
                            .requestMatchers("/admin/**").hasRole("ADMIN")
                            .anyRequest().authenticated()
                    );
                    return http.build();
                }
                ```

                ## 三、总结

                良好的目录分层、统一的异常兜底以及前后端双重表单验证，是保障 Web 应用**高内聚、低耦合、易扩展**的关键基石。
                """,
                admin, catSpring, Set.of(tBoot, tThymeleaf, tSec, tCourse),
                true, 328, 46, LocalDateTime.now().minusDays(6)
        );

        Article a2 = createArticle(
                "MySQL 8.0 索引底层原理与慢查询优化实战指南",
                "从 InnoDB B+ 树聚簇索引结构出发，结合最左前缀匹配原则与 EXPLAIN 执行计划，总结 Web 系统高频查询场景的数据库调优策略。",
                """
                ## 一、为什么 InnoDB 选择 B+ 树？

                相比平衡二叉树与 Hash 索引，**B+ 树**非叶子节点仅存放键值而不存放行数据，使得单个 16KB 数据页能够容纳更多索引项，树高通常维持在 **3~4 层**，即可支撑千万级数据的高效检索。

                > 提示：叶子节点之间通过双向链表顺序连接，使得 `ORDER BY` 排序与范围查询（`BETWEEN`、`>`、`<`）极其高效。

                ## 二、联合索引与最左前缀原则

                以博客文章表 `blog_article` 为例，由于首页高频执行按状态筛选并按置顶和创建时间倒序分页：

                ```sql
                CREATE INDEX idx_article_status_created
                ON blog_article (status, pinned, created_at);
                ```

                ### 常见索引失效场景排查

                1. 在索引列上进行函数运算或隐式类型转换；
                2. `LIKE '%关键词'` 以通配符开头导致无法利用前缀有序性；
                3. 违背联合索引最左匹配列，跳过首列直接查询后续列。

                合理建立外键关联索引与覆盖索引，能让列表分页接口响应稳定保持在 **10ms 以内**。
                """,
                admin, catDb, Set.of(tJpa, tArch),
                true, 264, 38, LocalDateTime.now().minusDays(5)
        );

        Article a3 = createArticle(
                "原生 Fetch API 实现流畅的 Ajax 无刷新评论与表单校验",
                "告别整页刷新闪烁！详解如何使用现代原生 Fetch API 配合后端 @RestController 与 @Valid 注解，打造丝滑的异步点赞、楼中楼回复与实时校验体验。",
                """
                ## 一、为什么需要 Ajax 异步交互？

                在传统表单提交模式下，用户每发表一条评论或点一次赞，浏览器都会重新请求整个 HTML 文档并重置滚动条位置。引入 **Ajax（Asynchronous JavaScript and XML/JSON）** 后，只需在后台交换轻量级 JSON 数据并局部更新 DOM 节点。

                ## 二、前后端协作流程

                1. **前端即时校验**：检查字数限制与必填项，禁用提交按钮防止重复点击；
                2. **异步发送 JSON**：通过 `fetch('/api/comments', { method: 'POST', ... })` 提交数据；
                3. **后端 Bean Validation**：使用 `@Valid` 对 DTO 进行二次安全校验，返回统一 `ApiResponse<T>` 结构；
                4. **动态插入评论卡片**：成功回调后渲染新节点并平滑滚动定位。

                ```javascript
                async function likeArticle(articleId) {
                    const res = await fetch(`/api/articles/${articleId}/like`, { method: 'POST' });
                    const json = await res.json();
                    if (json.success) {
                        document.querySelector('#likeCount').textContent = json.data;
                    }
                }
                ```

                配合轻量的 Toast 消息提示组件，交互反馈清晰自然。
                """,
                suwan, catFront, Set.of(tAjax, tThymeleaf),
                false, 195, 29, LocalDateTime.now().minusDays(3)
        );

        Article a4 = createArticle(
                "Spring Security 认证流程拆解与 RBAC 角色权限设计",
                "梳理 UserDetailsService、PasswordEncoder 与 SecurityContextHolder 的协作机制，讲解如何在页面模板与控制器接口两个层面同时收口权限。",
                """
                ## 一、认证（Authentication）与授权（Authorization）

                Web 安全的核心可以概括为两个问题：
                * **你是谁（认证）**：通过用户名与 `BCryptPasswordEncoder` 盐值哈希比对确认身份；
                * **你能做什么（授权）**：根据角色（如 `ROLE_USER`、`ROLE_ADMIN`）判定目标路由或数据资源的访问许可。

                ## 二、前后端双重权限防护

                仅仅在前端隐藏“删除”或“管理后台”按钮是不够的，必须在后端服务层同步校验资源归属权：

                ```java
                boolean canEdit = currentUser.getRole() == Role.ADMIN
                        || article.getAuthor().getId().equals(currentUser.getId());
                if (!canEdit) {
                    throw new SecurityException("您没有权限编辑该文章");
                }
                ```

                同时借助 `thymeleaf-extras-springsecurity6` 扩展标签 `sec:authorize="hasRole('ADMIN')"`，可以在视图层按需展示管理入口。
                """,
                linxi, catSpring, Set.of(tBoot, tSec, tArch),
                false, 173, 24, LocalDateTime.now().minusDays(2)
        );

        Article a5 = createArticle(
                "图解动态规划与滑动窗口：高频字符串子串问题归纳",
                "提炼滑动窗口双指针模板与状态转移方程推导套路，通过清晰的代码注释攻克无重复字符最长子串与最小覆盖子串问题。",
                """
                ## 一、滑动窗口通用模板

                面对连续子数组或子串的最值问题，**滑动窗口（Sliding Window）** 能将暴力枚举的 `O(n²)` 时间复杂度优化至线性 `O(n)`。

                ```java
                public int lengthOfLongestSubstring(String s) {
                    int[] lastIndex = new int[128];
                    Arrays.fill(lastIndex, -1);
                    int left = 0, maxLen = 0;
                    for (int right = 0; right < s.length(); right++) {
                        char ch = s.charAt(right);
                        left = Math.max(left, lastIndex[ch] + 1);
                        maxLen = Math.max(maxLen, right - left + 1);
                        lastIndex[ch] = right;
                    }
                    return maxLen;
                }
                ```

                ## 二、解题心法小结

                * **右指针 `right`**：主动向右扩张，探索可行解；
                * **左指针 `left`**：当窗口不满足约束条件时收缩左边界；
                * 在每次窗口合法时更新全局最优答案。
                """,
                linxi, catAlgo, Set.of(tAlgo),
                false, 148, 21, LocalDateTime.now().minusDays(1)
        );

        Article a6 = createArticle(
                "《Web系统开发》课程设计从需求分析到答辩演示全攻略",
                "结合课程设计评分细则，整理从 ER 图绘制、数据库规范命名、核心代码注释到 3 分钟高分答辩演示的实用清单。",
                """
                ## 一、如何让课程设计作品脱颖而出？

                对照课程设计检查标准，拿到 **优秀（90+）** 的项目往往具备以下四个特质：

                1. **业务闭环完整**：前台浏览互动 + 个人创作中心 + 后台审核统计，角色分工鲜明；
                2. **代码结构清晰**：严格遵循 `controller` -> `service` -> `repository` -> `entity` 分层；
                3. **界面美观统一**：配色协调、排版留白考究，具备数据可视化图表与响应式适配；
                4. **安全细节到位**：密码加密存储、Markdown 防 XSS 转义、前后端双重参数校验。

                ## 二、答辩演示建议流程（3分钟黄金节奏）

                * **前 30 秒**：简述技术栈架构与核心表关系；
                * **中间 2 分钟**：现场演示“游客阅读/搜索 -> 注册登录 -> 发布 Markdown 文章与 Ajax 评论 -> 管理员登录查看可视化大屏并置顶/管理内容”；
                * **最后 30 秒**：亮点技术总结（Spring Security 鉴权、响应式 UI 与防注入设计）。
                """,
                suwan, catCampus, Set.of(tCourse, tArch),
                false, 212, 35, LocalDateTime.now().minusHours(8)
        );

        // 5. 初始化评论与楼中楼回复
        Comment c1 = createComment(a1, linxi, null,
                "架构分层非常清晰！服务端 CommonMark 渲染配合开启 escapeHtml 防 XSS 的思路很值得在报告里重点写。",
                LocalDateTime.now().minusDays(5));
        createComment(a1, admin, c1,
                "谢谢认可！答辩的时候如果老师问到安全性设计，正好结合 BCrypt 密码加密和 XSS 防护一起展示。",
                LocalDateTime.now().minusDays(5).plusHours(2));
        createComment(a1, suwan, null,
                "界面排版好清爽，阅读耗时自动估算的小细节很赞！",
                LocalDateTime.now().minusDays(4));

        Comment c2 = createComment(a2, suwan, null,
                "联合索引 `(status, pinned, created_at)` 正好对应首页文章列表的查询和排序字段，学到了！",
                LocalDateTime.now().minusDays(3));
        createComment(a2, admin, c2,
                "没错，这样在筛选已发布文章并按置顶+时间排序时可以直接利用索引顺序，避免 filesort。",
                LocalDateTime.now().minusDays(3).plusHours(1));

        createComment(a3, admin, null,
                "原生 Fetch API 配合 async/await 比以前引入沉重的 jQuery 清爽太多了。",
                LocalDateTime.now().minusDays(2));
        createComment(a6, linxi, null,
                "3 分钟答辩黄金节奏总结得太实用了，先收藏备用！",
                LocalDateTime.now().minusHours(4));

        // 6. 初始化系统公告
        Announcement ann1 = new Announcement();
        ann1.setTitle("欢迎访问云栖技术博客社区");
        ann1.setContent("本系统基于 Spring Boot 3.2 + Spring Security 6 + JPA + Thymeleaf 构建，支持 Markdown 创作、楼中楼评论与后台可视化数据管理。");
        ann1.setPublished(true);

        Announcement ann2 = new Announcement();
        ann2.setTitle("演示账号与体验指引");
        ann2.setContent("管理员体验账号：admin / 123456；普通创作者账号：linxi / 123456 或 suwan / 123456，也可直接注册新账号体验完整流程。");
        ann2.setPublished(true);

        announcementRepository.saveAll(List.of(ann1, ann2));

        // 7. 初始化演示审计日志记录
        operationLogRepository.saveAll(List.of(
                createAuditLog("admin", "ADMIN", "用户认证", "账号登录系统", "POST", "/login",
                        true, 18L, "通过 Spring Security 认证登录成功", LocalDateTime.now().minusDays(2)),
                createAuditLog("admin", "ADMIN", "文章创作", "保存或发布文章", "POST", "/user/article/save",
                        true, 34L, "操作执行成功", LocalDateTime.now().minusDays(2).plusMinutes(15)),
                createAuditLog("linxi", "USER", "评论互动", "发表评论或楼中楼回复", "POST", "/api/comments",
                        true, 12L, "评论发表成功", LocalDateTime.now().minusDays(1)),
                createAuditLog("admin", "ADMIN", "文章管理", "切换文章置顶状态", "POST", "/admin/articles/" + a1.getId() + "/toggle-pin",
                        true, 9L, "操作执行成功", LocalDateTime.now().minusHours(6))
        ));
    }

    private User createUser(String username, String nickname, String email, Role role, String bio) {
        User u = new User();
        u.setUsername(username);
        u.setNickname(nickname);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode("123456"));
        u.setRole(role);
        u.setEnabled(true);
        u.setBio(bio);
        return userRepository.save(u);
    }

    private Category createCategory(String name, String desc, String icon, int order) {
        Category c = new Category();
        c.setName(name);
        c.setDescription(desc);
        c.setIcon(icon);
        c.setSortOrder(order);
        return categoryRepository.save(c);
    }

    private Tag createTag(String name, String color) {
        Tag t = new Tag();
        t.setName(name);
        t.setColor(color);
        return tagRepository.save(t);
    }

    private Article createArticle(String title, String summary, String content,
                                  User author, Category category, Set<Tag> tags,
                                  boolean pinned, int views, int likes, LocalDateTime createdAt) {
        Article a = new Article();
        a.setTitle(title);
        a.setSummary(summary);
        a.setContent(content.stripIndent().trim());
        a.setAuthor(author);
        a.setCategory(category);
        a.setTags(new LinkedHashSet<>(tags));
        a.setStatus(ArticleStatus.PUBLISHED);
        a.setPinned(pinned);
        a.setAllowComment(true);
        a.setViewCount(views);
        a.setLikeCount(likes);
        a.setCreatedAt(createdAt);
        return articleRepository.save(a);
    }

    private Comment createComment(Article article, User author, Comment parent, String content, LocalDateTime time) {
        Comment c = new Comment();
        c.setArticle(article);
        c.setAuthor(author);
        c.setParent(parent);
        c.setContent(content);
        c.setApproved(true);
        c.setCreatedAt(time);
        return commentRepository.save(c);
    }

    private OperationLog createAuditLog(String operator, String role, String module, String action,
                                        String method, String uri, boolean success, long costMs,
                                        String detail, LocalDateTime time) {
        OperationLog log = new OperationLog();
        log.setOperator(operator);
        log.setOperatorRole(role);
        log.setModule(module);
        log.setAction(action);
        log.setRequestMethod(method);
        log.setRequestUri(uri);
        log.setClientIp("127.0.0.1");
        log.setSuccess(success);
        log.setCostMs(costMs);
        log.setDetail(detail);
        log.setCreatedAt(time);
        return log;
    }
}

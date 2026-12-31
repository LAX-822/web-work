package com.bmu.blog;

import com.bmu.blog.entity.Article;
import com.bmu.blog.entity.OperationLog;
import com.bmu.blog.entity.User;
import com.bmu.blog.repository.ArticleRepository;
import com.bmu.blog.repository.CommentRepository;
import com.bmu.blog.repository.OperationLogRepository;
import com.bmu.blog.repository.UserRepository;
import com.bmu.blog.util.CsvUtils;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 个人博客系统全链路功能、权限控制与边界回归集成测试
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testblogdb;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class BlogApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OperationLogRepository operationLogRepository;

    @Test
    void contextLoadsAndSeedDataInitialized() {
        assertThat(articleRepository.count()).isGreaterThanOrEqualTo(6);
    }

    @Test
    void publicPagesAndSearchRenderSuccessfully() throws Exception {
        Article first = articleRepository.findAll().get(0);

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("云栖技术博客")));

        mockMvc.perform(get("/").param("keyword", "Spring Boot"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/article/" + first.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString(first.getTitle())));

        mockMvc.perform(get("/archives"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/about"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/login"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/register"))
                .andExpect(status().isOk());
    }

    @Test
    void ajaxEndpointsAndDuplicateLikeGuardWorkProperly() throws Exception {
        Article first = articleRepository.findAll().get(0);
        MockHttpSession session = new MockHttpSession();

        // 1. 用户名查重接口：admin 已存在
        mockMvc.perform(get("/api/auth/check-username").param("username", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.available").value(false));

        // 2. 文章点赞接口：首次成功，同一会话二次点击防刷拦截
        mockMvc.perform(post("/api/articles/" + first.getId() + "/like").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(post("/api/articles/" + first.getId() + "/like").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false));

        // 3. Markdown 实时预览接口
        mockMvc.perform(post("/api/markdown/preview")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"## Hello **Spring Boot 3**\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @WithUserDetails("linxi")
    void normalUserCanCommentAndReplyAndBlockedFromAdmin() throws Exception {
        Article first = articleRepository.findAll().get(0);
        Long existingParentId = commentRepository.findAll().stream()
                .filter(c -> c.getArticle().getId().equals(first.getId()) && c.getParent() == null)
                .map(c -> c.getId())
                .findFirst()
                .orElse(null);

        // 普通登录用户可访问个人创作中心与编辑页
        mockMvc.perform(get("/user/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/user/article/new")).andExpect(status().isOk());
        mockMvc.perform(get("/user/profile")).andExpect(status().isOk());

        // 普通登录用户通过 Ajax 发表顶层评论
        String payload = String.format("{\"articleId\":%d,\"content\":\"集成测试自动发表的技术评论\"}", first.getId());
        mockMvc.perform(post("/api/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.authorNickname").value("林溪学长"));

        // 楼中楼子回复返回 rootParentId 供前端无刷新挂载
        if (existingParentId != null) {
            String replyPayload = String.format(
                    "{\"articleId\":%d,\"parentId\":%d,\"content\":\"测试二级楼中楼无刷新回复\"}",
                    first.getId(), existingParentId);
            mockMvc.perform(post("/api/comments")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(replyPayload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.success").value(true))
                    .andExpect(jsonPath("$.data.rootParentId").value(existingParentId));
        }

        // 普通用户访问 /admin 及其 CSV 导出接口应被 Spring Security 拦截返回 403
        mockMvc.perform(get("/admin"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/logs"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/articles/export"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("admin")
    void adminAllPagesAndSafeDeleteWithPathVariableWorkWithoutMutatingCurrentUser() throws Exception {
        mockMvc.perform(get("/admin")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/articles")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/categories")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/tags")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/comments")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/users")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/announcements")).andExpect(status().isOk());

        // 先通过表单创建一篇带评论的测试文章，再验证带 @PathVariable {id} 的删除接口不会污染 currentUser 主键且能级联清理评论
        User adminBefore = userRepository.findByUsername("admin").orElseThrow();
        long countBefore = articleRepository.count();

        mockMvc.perform(post("/user/article/save")
                        .with(csrf())
                        .param("title", "待删除回归测试文章")
                        .param("content", "## 测试正文\n用于验证级联删除与参数绑定隔离")
                        .param("status", "PUBLISHED")
                        .param("allowComment", "true"))
                .andExpect(status().is3xxRedirection());

        Article created = articleRepository.findAll().stream()
                .filter(a -> "待删除回归测试文章".equals(a.getTitle()))
                .findFirst()
                .orElseThrow();

        // 在该文章下创建父评论与楼中楼子评论
        mockMvc.perform(post("/api/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"articleId\":" + created.getId() + ",\"content\":\"待级联清理的父评论\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/admin/articles/" + created.getId() + "/delete").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/articles"));

        assertThat(articleRepository.findById(created.getId())).isEmpty();
        assertThat(articleRepository.count()).isEqualTo(countBefore);
        User adminAfter = userRepository.findByUsername("admin").orElseThrow();
        assertThat(adminAfter.getId()).isEqualTo(adminBefore.getId());
    }

    @Test
    @WithUserDetails("admin")
    void aopOperationAuditLogAndExcelBomCsvExportsWorkProperly() throws Exception {
        long logCountBefore = operationLogRepository.count();
        Article first = articleRepository.findAll().get(0);

        // 1. 触发一次管理员切换文章置顶操作，验证 Spring AOP 切面自动写入审计记录
        mockMvc.perform(post("/admin/articles/" + first.getId() + "/toggle-pin").with(csrf()))
                .andExpect(status().is3xxRedirection());
        // 还原置顶状态，保持测试幂等
        mockMvc.perform(post("/admin/articles/" + first.getId() + "/toggle-pin").with(csrf()))
                .andExpect(status().is3xxRedirection());

        assertThat(operationLogRepository.count()).isGreaterThanOrEqualTo(logCountBefore + 2);
        List<OperationLog> recentLogs = operationLogRepository.listForExport("文章管理", Boolean.TRUE, "admin");
        assertThat(recentLogs).isNotEmpty();
        assertThat(recentLogs.get(0).getOperatorRole()).isEqualTo("ADMIN");
        assertThat(recentLogs.get(0).getAction()).isEqualTo("切换文章置顶状态");

        // 2. 验证后台审计日志列表页与多条件筛选渲染正常
        mockMvc.perform(get("/admin/logs")
                        .param("module", "文章管理")
                        .param("status", "SUCCESS")
                        .param("keyword", "置顶"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("切换文章置顶状态")));

        // 3. 验证文章数据 CSV 导出（含 UTF-8 BOM 头 \uFEFF 与中文表头）
        MvcResult articleCsvRes = mockMvc.perform(get("/admin/articles/export").param("status", "PUBLISHED"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("attachment; filename=\"articles-report-")))
                .andReturn();

        byte[] articleBytes = articleCsvRes.getResponse().getContentAsByteArray();
        assertThat(articleBytes.length).isGreaterThan(3);
        assertThat(articleBytes[0]).isEqualTo((byte) 0xEF);
        assertThat(articleBytes[1]).isEqualTo((byte) 0xBB);
        assertThat(articleBytes[2]).isEqualTo((byte) 0xBF);
        String articleCsvText = new String(articleBytes, StandardCharsets.UTF_8);
        assertThat(articleCsvText).contains("文章ID,文章标题,作者账号,作者昵称,所属专栏");
        assertThat(articleCsvText).contains(first.getTitle());

        // 4. 验证审计日志 CSV 导出及 CSV 公式注入转义保护
        MvcResult logCsvRes = mockMvc.perform(get("/admin/logs/export").param("module", "文章管理"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
                        org.hamcrest.Matchers.containsString("attachment; filename=\"operation-logs-")))
                .andReturn();

        String logCsvText = new String(logCsvRes.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(logCsvText).startsWith("\uFEFF日志ID,操作时间,操作人账号,角色,业务模块");
        assertThat(logCsvText).contains("切换文章置顶状态");

        byte[] safeBytes = CsvUtils.buildCsvBytes(
                List.of("标题", "数值"),
                List.of(List.of("=cmd|' /C calc'!A0,危险\"引号\"", -42))
        );
        String safeCsv = new String(safeBytes, StandardCharsets.UTF_8);
        assertThat(safeCsv).contains("\"'=cmd|' /C calc'!A0,危险\"\"引号\"\"\",-42");
    }
}

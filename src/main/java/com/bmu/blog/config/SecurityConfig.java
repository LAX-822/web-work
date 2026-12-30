package com.bmu.blog.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security 6 安全与权限访问控制配置
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**", "/api/**"))
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))
                .authorizeHttpRequests(auth -> auth
                        // 静态资源放行
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/uploads/**", "/favicon.ico").permitAll()
                        // 前台公开浏览与认证路由放行
                        .requestMatchers("/", "/article/**", "/category/**", "/tag/**", "/archives", "/about").permitAll()
                        .requestMatchers("/login", "/register", "/error/**").permitAll()
                        // 公开 Ajax 接口（用户名检测、文章点赞、Markdown预览）
                        .requestMatchers("/api/auth/**", "/api/articles/*/like", "/api/markdown/preview").permitAll()
                        // H2 控制台（仅开发环境启用）
                        .requestMatchers("/h2-console/**").permitAll()
                        // 后台管理路由仅允许 ADMIN 角色访问
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                        // 个人中心与其他写操作接口需登录认证
                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/", false)
                        .failureUrl("/login?error=true")
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/?logout=true")
                        .permitAll()
                )
                .exceptionHandling(ex -> ex
                        .accessDeniedPage("/error/403")
                );

        return http.build();
    }
}

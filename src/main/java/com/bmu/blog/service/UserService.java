package com.bmu.blog.service;

import com.bmu.blog.dto.ProfileUpdateRequest;
import com.bmu.blog.dto.RegisterRequest;
import com.bmu.blog.entity.Role;
import com.bmu.blog.entity.User;
import com.bmu.blog.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * 用户管理与认证业务逻辑服务
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public User getById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }

    public boolean isUsernameTaken(String username) {
        return userRepository.existsByUsername(username.trim());
    }

    /**
     * 注册新普通用户
     */
    @Transactional
    public User register(RegisterRequest req) {
        String username = req.getUsername().trim();
        String email = req.getEmail().trim().toLowerCase();

        if (!req.getPassword().equals(req.getConfirmPassword())) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("该用户名已被注册，请更换");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("该电子邮箱已被绑定，请更换");
        }

        User user = new User();
        user.setUsername(username);
        user.setNickname(req.getNickname().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole(Role.USER);
        user.setEnabled(true);
        user.setBio("热爱编程与技术分享的社区成员");
        return userRepository.save(user);
    }

    /**
     * 更新个人基本资料
     */
    @Transactional
    public User updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = getById(userId);
        String email = req.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailAndIdNot(email, userId)) {
            throw new IllegalArgumentException("该邮箱已被其他账号使用");
        }
        user.setNickname(req.getNickname().trim());
        user.setEmail(email);
        user.setBio(req.getBio() != null ? req.getBio().trim() : "");
        if (req.getAvatar() != null) {
            user.setAvatar(req.getAvatar().trim());
        }
        return userRepository.save(user);
    }

    /**
     * 修改登录密码
     */
    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword, String confirmPassword) {
        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("新密码长度不能少于6位");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的新密码不一致");
        }
        User user = getById(userId);
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("原密码校验失败");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    /**
     * 后台查询用户列表（支持关键词搜索）
     */
    public List<User> listUsersForAdmin(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return userRepository.findAllByOrderByCreatedAtDesc();
        }
        String kw = keyword.trim();
        return userRepository.findByUsernameContainingIgnoreCaseOrNicknameContainingIgnoreCaseOrderByCreatedAtDesc(kw, kw);
    }

    /**
     * 管理员冻结/解冻用户账号
     */
    @Transactional
    public User toggleUserStatus(Long targetUserId, String currentAdminUsername) {
        User target = getById(targetUserId);
        if (target.getUsername().equals(currentAdminUsername)) {
            throw new IllegalArgumentException("不能冻结当前正在登录的管理员自身账号");
        }
        target.setEnabled(!target.isEnabled());
        return userRepository.save(target);
    }
}

package com.bmu.blog.repository;

import com.bmu.blog.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/**
 * 用户数据访问接口
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, Long id);

    List<User> findAllByOrderByCreatedAtDesc();

    List<User> findByUsernameContainingIgnoreCaseOrNicknameContainingIgnoreCaseOrderByCreatedAtDesc(
            String usernameKeyword, String nicknameKeyword);
}

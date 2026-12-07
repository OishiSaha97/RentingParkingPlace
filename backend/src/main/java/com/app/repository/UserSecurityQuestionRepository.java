package com.app.repository;

import com.app.entity.UserSecurityQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserSecurityQuestionRepository extends JpaRepository<UserSecurityQuestion, Long> {
    List<UserSecurityQuestion> findByUserId(Long userId);
}

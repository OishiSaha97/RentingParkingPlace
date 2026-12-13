package com.app.repository;

import com.app.entity.UserSecurityQuestion;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface UserSecurityQuestionRepository extends MongoRepository<UserSecurityQuestion, Long> {
    List<UserSecurityQuestion> findByUserId(Long userId);
}

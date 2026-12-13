package com.app.repository;

import com.app.entity.Role;
import com.app.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserRepositoryCustom {
    Page<User> searchUsers(String q, Role role, Pageable pageable);
}

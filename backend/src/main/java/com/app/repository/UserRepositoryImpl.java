package com.app.repository;

import com.app.entity.Role;
import com.app.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@RequiredArgsConstructor
public class UserRepositoryImpl implements UserRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public Page<User> searchUsers(String q, Role role, Pageable pageable) {
        List<Criteria> criteria = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            String escaped = Pattern.quote(q.trim());
            criteria.add(new Criteria().orOperator(
                    Criteria.where("email").regex(escaped, "i"),
                    Criteria.where("fullName").regex(escaped, "i")
            ));
        }
        if (role != null) {
            criteria.add(Criteria.where("role").is(role));
        }

        Query query = new Query();
        if (!criteria.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(criteria.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, User.class);
        query.with(pageable);
        List<User> content = mongoTemplate.find(query, User.class);
        return new PageImpl<>(content, pageable, total);
    }
}

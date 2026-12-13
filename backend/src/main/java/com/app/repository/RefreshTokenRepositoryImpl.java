package com.app.repository;

import com.app.entity.RefreshToken;
import com.mongodb.client.result.UpdateResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

@RequiredArgsConstructor
public class RefreshTokenRepositoryImpl implements RefreshTokenRepositoryCustom {

    private final MongoTemplate mongoTemplate;

    @Override
    public long revokeAllByUserId(Long userId) {
        Query query = Query.query(Criteria.where("userId").is(userId).and("revoked").is(false));
        UpdateResult result = mongoTemplate.updateMulti(query, Update.update("revoked", true), RefreshToken.class);
        return result.getModifiedCount();
    }
}

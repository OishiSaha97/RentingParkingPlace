package com.app.config;

import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SequenceGeneratorService {

    private final MongoDatabaseFactory mongoDatabaseFactory;

    public long generateSequence(String seqName) {
        return generateSequenceBatch(seqName, 1);
    }

    public long generateSequenceBatch(String seqName, int count) {
        int safeCount = Math.max(1, count);
        MongoCollection<Document> counters = mongoDatabaseFactory.getMongoDatabase().getCollection("counters");
        Document updated = counters.findOneAndUpdate(
                Filters.eq("_id", seqName),
                Updates.inc("seq", (long) safeCount),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER).upsert(true)
        );
        long end = updated != null && updated.get("seq") != null
                ? ((Number) updated.get("seq")).longValue()
                : safeCount;
        return end - safeCount + 1;
    }
}

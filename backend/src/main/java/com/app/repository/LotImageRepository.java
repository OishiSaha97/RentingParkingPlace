package com.app.repository;

import com.app.entity.LotImage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface LotImageRepository extends MongoRepository<LotImage, Long> {
    List<LotImage> findByLotIdOrderByCreatedAtAsc(Long lotId);
    int countByLotId(Long lotId);
    Optional<LotImage> findByIdAndLotId(Long id, Long lotId);
    Optional<LotImage> findByFileName(String fileName);
}

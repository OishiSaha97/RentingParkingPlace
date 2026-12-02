package com.app.repository;

import com.app.entity.LotImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LotImageRepository extends JpaRepository<LotImage, Long> {
    List<LotImage> findByLotIdOrderByCreatedAtAsc(Long lotId);
    int countByLotId(Long lotId);
    Optional<LotImage> findByIdAndLotId(Long id, Long lotId);
    Optional<LotImage> findByFileName(String fileName);
}

package com.app.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "lot_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LotImage {

    @Id
    private Long id;

    @Indexed
    private Long lotId;

    @Indexed(unique = true)
    private String fileName;

    private String originalName;

    private String contentType;

    private long sizeBytes;

    @Builder.Default
    private Instant createdAt = Instant.now();
}

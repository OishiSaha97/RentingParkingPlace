package com.app.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "user_security_questions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserSecurityQuestion {

    @Id
    private Long id;

    @Indexed
    private Long userId;

    private String questionText;

    private String answerHash;

    @Builder.Default
    private Instant createdAt = Instant.now();
}

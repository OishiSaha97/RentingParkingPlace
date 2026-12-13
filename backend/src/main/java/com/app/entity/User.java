package com.app.entity;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    private Long id;

    private String fullName;

    @Indexed(unique = true)
    private String email;

    private String phone;

    private String passwordHash;

    private Role role;

    @Builder.Default
    private boolean enabled = true;

    @Builder.Default
    private int resetFailedAttempts = 0;

    private Instant resetWindowStart;

    private Instant resetLockedUntil;

    @Builder.Default
    private Instant createdAt = Instant.now();
}

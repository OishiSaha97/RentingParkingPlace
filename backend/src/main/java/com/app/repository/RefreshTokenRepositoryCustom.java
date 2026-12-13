package com.app.repository;

public interface RefreshTokenRepositoryCustom {
    long revokeAllByUserId(Long userId);
}

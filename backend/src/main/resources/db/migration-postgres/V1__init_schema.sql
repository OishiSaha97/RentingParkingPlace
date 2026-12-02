CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(180) NOT NULL,
    phone VARCHAR(30) NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_users_email UNIQUE (email)
);

CREATE TABLE refresh_tokens (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_refresh_tokens_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE
);

CREATE TABLE parking_lots (
    id BIGSERIAL PRIMARY KEY,
    owner_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    latitude DECIMAL(9, 6) NOT NULL,
    longitude DECIMAL(9, 6) NOT NULL,
    price_per_hour DECIMAL(8, 2) NOT NULL,
    opening_time TIME NULL,
    closing_time TIME NULL,
    is_24h BOOLEAN NOT NULL DEFAULT FALSE,
    is_covered BOOLEAN NOT NULL DEFAULT FALSE,
    has_ev_charging BOOLEAN NOT NULL DEFAULT FALSE,
    timezone VARCHAR(64) NOT NULL DEFAULT 'Europe/Berlin',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    reject_reason VARCHAR(500) NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_parking_lots_owner FOREIGN KEY (owner_id) REFERENCES users (id)
);

CREATE TABLE parking_slots (
    id BIGSERIAL PRIMARY KEY,
    lot_id BIGINT NOT NULL,
    slot_number VARCHAR(20) NOT NULL,
    type VARCHAR(20) NOT NULL DEFAULT 'STANDARD',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_parking_slots_lot_number UNIQUE (lot_id, slot_number),
    CONSTRAINT fk_parking_slots_lot FOREIGN KEY (lot_id) REFERENCES parking_lots (id) ON DELETE CASCADE
);

CREATE TABLE lot_images (
    id BIGSERIAL PRIMARY KEY,
    lot_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    original_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_lot_images_file_name UNIQUE (file_name),
    CONSTRAINT fk_lot_images_lot FOREIGN KEY (lot_id) REFERENCES parking_lots (id) ON DELETE CASCADE
);

CREATE TABLE bookings (
    id BIGSERIAL PRIMARY KEY,
    booking_code VARCHAR(36) NOT NULL,
    user_id BIGINT NOT NULL,
    lot_id BIGINT NOT NULL,
    slot_id BIGINT NOT NULL,
    vehicle_plate VARCHAR(20) NOT NULL,
    start_time TIMESTAMPTZ NOT NULL,
    end_time TIMESTAMPTZ NOT NULL,
    total_price DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    cancelled_at TIMESTAMPTZ NULL,
    checked_in_at TIMESTAMPTZ NULL,
    CONSTRAINT uk_bookings_code UNIQUE (booking_code),
    CONSTRAINT fk_bookings_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_bookings_lot FOREIGN KEY (lot_id) REFERENCES parking_lots (id),
    CONSTRAINT fk_bookings_slot FOREIGN KEY (slot_id) REFERENCES parking_slots (id)
);

CREATE INDEX idx_parking_lots_status_lat_lng ON parking_lots (status, latitude, longitude);
CREATE INDEX idx_bookings_slot_time ON bookings (slot_id, start_time, end_time);
CREATE INDEX idx_bookings_user_time ON bookings (user_id, start_time);
CREATE INDEX idx_bookings_lot_time ON bookings (lot_id, start_time);

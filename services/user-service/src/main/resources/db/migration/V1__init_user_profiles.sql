-- V1__init_user_profiles.sql
-- Creates the user_profiles table for storing user profile data

CREATE TABLE IF NOT EXISTS user_profiles (
    id           UUID         NOT NULL DEFAULT gen_random_uuid(),
    user_id      UUID         NOT NULL,
    display_name VARCHAR(255),
    avatar_url   VARCHAR(500),
    phone        VARCHAR(20),
    timezone     VARCHAR(100) NOT NULL DEFAULT 'UTC',
    locale       VARCHAR(10)  NOT NULL DEFAULT 'en',
    created_at   TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at   TIMESTAMP    NOT NULL DEFAULT now(),

    CONSTRAINT pk_user_profiles PRIMARY KEY (id),
    CONSTRAINT uq_user_profiles_user_id UNIQUE (user_id)
);

CREATE INDEX IF NOT EXISTS idx_user_profiles_user_id ON user_profiles (user_id);

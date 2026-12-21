BEGIN;

CREATE TABLE IF NOT EXISTS gak_user_recovery_binding (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES gak_user (id) ON DELETE CASCADE,
    channel_type VARCHAR(32) NOT NULL,
    target_identifier VARCHAR(128) NOT NULL,
    verified BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

-- 同一用户每种渠道维护一条当前绑定记录
CREATE UNIQUE INDEX IF NOT EXISTS uk_gak_recovery_binding_user_channel
    ON gak_user_recovery_binding (user_id, channel_type);

-- 同一渠道下，已验证的目标标识（如小写归一化后的邮箱、手机号）全局唯一，防止同号多绑歧义，同时兼容历史未验证数据
CREATE UNIQUE INDEX IF NOT EXISTS uk_gak_recovery_binding_verified_target
    ON gak_user_recovery_binding (channel_type, LOWER(target_identifier))
    WHERE verified = TRUE;

CREATE TABLE IF NOT EXISTS gak_password_reset_challenge (
    id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES gak_user (id) ON DELETE CASCADE,
    scene VARCHAR(32) NOT NULL,
    channel_type VARCHAR(32),
    target_identifier VARCHAR(128),
    code_hash VARCHAR(128),
    verify_fail_count INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    request_ip VARCHAR(64),
    contact_note VARCHAR(120),
    expires_at TIMESTAMP NOT NULL,
    used_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL,
    CHECK ((scene = 'ADMIN_ASSIST') = (channel_type IS NULL))
);

-- 支撑按用户+场景查询最新挑战及统计单账号冷却期/当日发信次数
CREATE INDEX IF NOT EXISTS idx_gak_pwd_challenge_user_scene_created
    ON gak_password_reset_challenge (user_id, scene, created_at DESC);

-- 支撑按真实客户端 IP 统计小时/日请求频次
CREATE INDEX IF NOT EXISTS idx_gak_pwd_challenge_ip_created
    ON gak_password_reset_challenge (request_ip, created_at DESC);

-- 支撑统计全站当日外发邮件/短信总量，触发全局日熔断保护
CREATE INDEX IF NOT EXISTS idx_gak_pwd_challenge_channel_created
    ON gak_password_reset_challenge (channel_type, created_at DESC);

COMMIT;

CREATE TABLE IF NOT EXISTS jwt_sessions (
    jti CHAR(32) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,
    profile_id INT NOT NULL,
    expires_utc DATETIME(6) NOT NULL,
    INDEX ix_jwt_expiry (expires_utc)
) ENGINE=InnoDB;

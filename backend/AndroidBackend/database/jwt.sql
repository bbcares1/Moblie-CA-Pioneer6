CREATE TABLE IF NOT EXISTS jwt_sessions (                             -- Ryan | Run once in the selected MySQL database.
    jti CHAR(32) CHARACTER SET ascii COLLATE ascii_bin PRIMARY KEY,   -- One random ID per sign-in.
    profile_id INT NOT NULL,                                          -- Existing profile ID from the login feature.
    expires_utc DATETIME(6) NOT NULL,                                 -- Lifetime in UTC.
    INDEX ix_jwt_expiry (expires_utc)                                 -- Supports clearing expired sessions.
) ENGINE=InnoDB;                                                      -- No existing profile or record tables are modified.

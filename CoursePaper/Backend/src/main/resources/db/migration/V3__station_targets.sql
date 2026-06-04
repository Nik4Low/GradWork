CREATE TABLE IF NOT EXISTS station_targets (
    id           VARCHAR(255) NOT NULL PRIMARY KEY,
    hostname     VARCHAR(255) NOT NULL,
    ip_override  VARCHAR(255),
    enabled      BOOLEAN      NOT NULL DEFAULT TRUE,
    last_seen_at TIMESTAMP,
    last_error   VARCHAR(1024)
);

CREATE INDEX IF NOT EXISTS idx_station_targets_enabled ON station_targets (enabled);

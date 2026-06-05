ALTER TABLE station_targets ADD COLUMN discovery_source VARCHAR(32);
ALTER TABLE station_targets ADD COLUMN last_discovered_at TIMESTAMP;
ALTER TABLE station_targets ADD COLUMN missing_discovery_cycles INT NOT NULL DEFAULT 0;

UPDATE station_targets SET discovery_source = 'manual' WHERE discovery_source IS NULL;

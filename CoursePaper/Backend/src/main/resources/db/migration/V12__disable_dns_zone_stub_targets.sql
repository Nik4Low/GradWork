UPDATE station_targets
SET enabled = false,
    discovery_source = COALESCE(discovery_source, 'dns')
WHERE enabled = true
  AND (
    LOWER(id) IN ('domaindnszones', 'forestdnszones')
    OR LOWER(id) LIKE '%dnszones%'
    OR LOWER(hostname) LIKE '%domaindnszones%'
    OR LOWER(hostname) LIKE '%forestdnszones%'
  );

-- Baseline schema (entities as of Phase 0). Existing LAB-DC DBs: baseline-on-migrate skips this script.

CREATE TABLE IF NOT EXISTS levels (
    level_id    VARCHAR(255) NOT NULL PRIMARY KEY,
    name        VARCHAR(255),
    background  VARCHAR(255),
    edges       JSONB,
    level_type  VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS nodes (
    node_id                      VARCHAR(255) NOT NULL PRIMARY KEY,
    level_id                     VARCHAR(255) REFERENCES levels (level_id),
    name                         VARCHAR(255),
    shape                        VARCHAR(255),
    color                        VARCHAR(255),
    size                         INTEGER,
    icon                         VARCHAR(255),
    hide_icon                    BOOLEAN,
    draggable                    BOOLEAN,
    border_radius                INTEGER,
    stroke_width                 INTEGER,
    stroke_color                 VARCHAR(255),
    stroke_dasharray             VARCHAR(255),
    label_direction              VARCHAR(255),
    label_position               VARCHAR(255),
    font_family                  VARCHAR(255),
    font_color                   VARCHAR(255),
    font_size                    INTEGER,
    device_type                  VARCHAR(255),
    ip_address                   VARCHAR(255),
    mac_address                  VARCHAR(255),
    operating_system             VARCHAR(255),
    department                   VARCHAR(255),
    status                       VARCHAR(255),
    cpu_load                     DOUBLE PRECISION,
    memory_load                  DOUBLE PRECISION,
    network_in_kbps              DOUBLE PRECISION,
    network_out_kbps             DOUBLE PRECISION,
    router_admin_username        VARCHAR(255),
    router_admin_password        VARCHAR(255),
    router_admin_url             VARCHAR(255),
    server_domain_name           VARCHAR(255),
    server_dns                   VARCHAR(255),
    server_dhcp                  VARCHAR(255),
    server_connected_stations    INTEGER,
    server_remote_endpoint       VARCHAR(255),
    workstation_role             VARCHAR(255),
    workstation_domain           VARCHAR(255),
    workstation_last_activity    VARCHAR(255),
    workstation_remote_endpoint  VARCHAR(255),
    addressing_type              VARCHAR(255),
    subnet_mask                  VARCHAR(255),
    gateway                      VARCHAR(255),
    dns_servers                  VARCHAR(255),
    domain_name                  VARCHAR(255),
    domain_group                 VARCHAR(255),
    station_name                 VARCHAR(255),
    switch_port_count            INTEGER,
    switch_vlan_config           VARCHAR(255),
    switch_management_ip         VARCHAR(255),
    child_layer_id               VARCHAR(255) REFERENCES levels (level_id)
);

CREATE TABLE IF NOT EXISTS floors (
    floor_id     VARCHAR(255) NOT NULL PRIMARY KEY,
    level_id     VARCHAR(255) REFERENCES levels (level_id),
    name         VARCHAR(255),
    floor_number INTEGER,
    edges        JSONB
);

CREATE TABLE IF NOT EXISTS floor_nodes (
    floor_node_id     VARCHAR(255) NOT NULL PRIMARY KEY,
    floor_id          VARCHAR(255) REFERENCES floors (floor_id),
    name              VARCHAR(255),
    shape             VARCHAR(255),
    color             VARCHAR(255),
    size              INTEGER,
    icon              VARCHAR(255),
    hide_icon         BOOLEAN,
    draggable         BOOLEAN,
    border_radius     INTEGER,
    stroke_width      INTEGER,
    stroke_color      VARCHAR(255),
    stroke_dasharray  VARCHAR(255),
    label_direction   VARCHAR(255),
    label_position    VARCHAR(255),
    font_family       VARCHAR(255),
    font_color        VARCHAR(255),
    font_size         INTEGER,
    child_layer_id    VARCHAR(255) REFERENCES levels (level_id)
);

CREATE TABLE IF NOT EXISTS edges (
    edge_id         VARCHAR(255) NOT NULL PRIMARY KEY,
    level_id        VARCHAR(255) REFERENCES levels (level_id),
    source_node_id  VARCHAR(255),
    target_node_id  VARCHAR(255),
    color           VARCHAR(255),
    label           VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS layouts (
    layout_id      BIGSERIAL PRIMARY KEY,
    level_id       VARCHAR(255) REFERENCES levels (level_id),
    node_id        VARCHAR(255) REFERENCES nodes (node_id),
    floor_node_id  VARCHAR(255) REFERENCES floor_nodes (floor_node_id),
    x              DOUBLE PRECISION,
    y              DOUBLE PRECISION
);

CREATE TABLE IF NOT EXISTS metric_snapshots (
    id                         BIGSERIAL PRIMARY KEY,
    hostname                   VARCHAR(255) NOT NULL,
    timestamp                  TIMESTAMP NOT NULL,
    cpu_percent                DOUBLE PRECISION,
    ram_total_gb               DOUBLE PRECISION,
    ram_used_gb                DOUBLE PRECISION,
    ram_used_percent           DOUBLE PRECISION,
    network_in_bytes_per_sec   BIGINT,
    network_out_bytes_per_sec  BIGINT,
    disk_usage_json            TEXT,
    ip_address                 VARCHAR(255),
    mac_address                VARCHAR(255),
    operating_system           VARCHAR(255),
    domain                     VARCHAR(255),
    status                     VARCHAR(255)
);

CREATE INDEX IF NOT EXISTS idx_ms_hostname_ts ON metric_snapshots (hostname, timestamp DESC);

CREATE TABLE IF NOT EXISTS app_users (
    username       VARCHAR(255) NOT NULL PRIMARY KEY,
    password_hash  VARCHAR(255) NOT NULL,
    display_name   VARCHAR(255) NOT NULL,
    role_name      VARCHAR(255) NOT NULL,
    enabled        BOOLEAN NOT NULL
);

CREATE TABLE IF NOT EXISTS person (
    pk         BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    id         BIGINT,
    first_name VARCHAR(255),
    last_name  VARCHAR(255),
    email      VARCHAR(255),
    gender     VARCHAR(255),
    country    VARCHAR(255),
    ip_address VARCHAR(255)
);

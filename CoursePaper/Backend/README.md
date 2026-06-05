# MCHS Monitoring — Backend

Spring Boot 3.5 + PostgreSQL (prod/dev) / H2 (tests).

## Profiles

| Profile | Where | JDBC |
|---------|-------|------|
| `dev` | LAB-DEV | `DB_URL` → `lab-dc.lab.local:5432/mchs_monitoring` |
| `prod` | LAB-DC (nssm) | `DB_URL` → `127.0.0.1:5432/mchs_monitoring` |
| `test` | Maven tests | In-memory H2 + Flyway V1–V7 |

Machine env-vars: see `application.properties.example`.

## Commands (LAB-DEV)

```powershell
cd testGradWork\CoursePaper\Backend
mvn test
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

Smoke scripts (from repo root):

```powershell
.\scripts\test-hygiene.ps1
.\scripts\test-secrets.ps1
```

## MetricsHub on LAB-DEV

Install once (Administrator PowerShell):

```powershell
cd testGradWork\CoursePaper\Backend
.\scripts\install-metricshub-dev.ps1   # download zip → C:\Program Files\MetricsHub
.\scripts\apply-metricshub-lab-config.ps1   # C:\ProgramData\MetricsHub\config\metricshub.yaml
```

**One command (3 windows: Backend, MetricsHub, Frontend):**

```powershell
.\scripts\run-all-dev.ps1
```

Or separately:

```powershell
.\scripts\run-metricshub-dev.ps1
```

If you see Log4j errors about `${ctx:outputDirectory}`, re-run `apply-metricshub-lab-config.ps1` and use the updated `run-metricshub-dev.ps1` (Java launcher + `metricshub-log4j2.xml`). Do **not** start `MetricsHubServiceManager.exe` directly on the zip install.

Dev profile uses `monitoring.transport=metricshub` (OTLP **http/protobuf** to `/internal/v1/metrics`), `supplement-ssh=false` (опрос только через MetricsHub agent). DNS discovery (`monitoring.discovery.dns.enabled=true`) заполняет `station_targets` и генерирует `metricshub.yaml`.

**OTLP smoke:** start backend on 8083 first (discovery sync + yaml gen), then `run-metricshub-dev.ps1`. Agent log must not show `GrpcClient UNAVAILABLE` (use `http/protobuf` only in yaml).

**DNS:** `scripts/discover-dns-zone.ps1` — zone walk на lab-dc; требует модуль DnsServer и права чтения зоны `lab.local`.

Template without secrets: `config/metricshub-lab.yaml.example`.

## Resilient monitoring (parallel poll + health)

- **TargetPollWorker** + **MonitoringPollScheduler** — parallel SSH poll (`monitoring.poll.pool-size`, default 8); TCP connect timeout 5 s (`monitoring.ssh.connect-timeout-sec`).
- **TargetPollCircuitBreaker** — after N connect failures, target is probed rarely (not skipped via config).
- **StationHealthService** — API/WS status: `online` | `stale` | `offline` from `station_targets.last_seen_at` (no frontend 120 s hold).
- **DnsZoneDiscoveryService** — DNS zone walk `lab.local` (subnet filter) → `station_targets`.
- **TargetRegistryService** — merge dns + topology; disable DNS targets after missed cycles.
- **MetricshubConfigGeneratorService** — dynamic MH yaml from enabled targets (FQDN).
- **WebSocket** — `/topic/station-updates` (single station patch) and debounced `/topic/stations` (full list).

Key properties: see `application.properties` and `application-dev.properties`.

## Phase 0 notes

- Schema managed by **Flyway** (`ddl-auto=validate`). Existing DB on LAB-DC: `baseline-on-migrate` at version 1; migrations **V2–V7** apply on deploy.
- Metrics: **MetricsHub agent** + OTLP ingest (`OtlpMetricsIngestService`); optional SSH supplement on lab hosts.

## Phase 1 (complete)

- **Node refactor**: core fields + `device_props` / `render_style` JSON (`V2__NodeRefactor` Flyway migration)
- **FloorNode merged** into `nodes` (`floor_id` FK); table `floor_nodes` removed
- **NodeMapper** — единый маппер DTO ↔ entity (заменил 4 копии в TopologyService)
- **Field encryption** — Jasypt для `routerAdminPassword` (`ENCRYPTION_KEY` env-var)
- **Topology upsert** — merge/reset/prune + partial REST
- **CORS** — из `cors.allowed-origins` / `CORS_ALLOWED_ORIGINS`

### Новая env-var (LAB-DEV / LAB-DC)

```powershell
[Environment]::SetEnvironmentVariable("ENCRYPTION_KEY", "<32+ chars random>", "Machine")
```

### Скрипты (PowerShell)

```powershell
.\scripts\run-test.ps1   # mvn test
.\scripts\run-dev.ps1    # dev profile, кавычки для -D уже внутри
```

| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/topology` | Upsert merge (default) |
| POST | `/api/topology?reset=true` | Full wipe + import |
| POST | `/api/topology?prune=true` | Upsert + delete levels not in payload |
| PUT | `/api/topology/levels/{id}` | Upsert single level |
| DELETE | `/api/topology/levels/{id}` | Delete level + cascade |
| POST | `/api/topology/levels/{id}/nodes` | Upsert nodes on level |
| POST | `/api/admin/topology/cleanup-legacy` | Remove legacy `main` tree (admin JWT) |

Removed: `GET /api/topology` (bulk JSON export), `POST /api/load-network-data`, file-based metrics ingest.

CORS: `cors.allowed-origins` or env `CORS_ALLOWED_ORIGINS`.

## Phase 2 (complete)

- **MetricsHub Community** on LAB-DEV — central collector (SSH to lab-dc / lab-dev / ws01)
- **OtlpMetricsIngestService** — `POST /internal/v1/metrics` (protobuf), updates `nodes` via `MetricSnapshotProcessor`
- **TargetPollWorker** — enabled when `monitoring.transport=ssh` or `monitoring.metricshub.supplement-ssh=true`
- **MetricSnapshotProcessor** — snapshot → Node + edges
- **Flyway V3** — таблица `station_targets`
- **Bootstrap seed** — lab devices on `building:glav_f2` (профили `dev`/`prod`, не `test`)
- **MetricsUpdatedEvent** — после каждого опроса станции (optional `stationId`) → **MetricsBroadcaster**

## Phase 4 (complete)

- **WebSocket STOMP** — endpoint `/ws` (SockJS), broker `/topic/*`
- **MetricsBroadcaster** — на `MetricsUpdatedEvent` публикует:
  - `/topic/station-updates` — один `StationDto` (patch)
  - `/topic/stations` — `List<StationDto>` (debounced full sync)
  - `/topic/logs` — новые строки лога мониторинга
- **StompAuthChannelInterceptor** — JWT в заголовке `Authorization: Bearer …` при STOMP CONNECT
- Фронт: `js/app/websocket.js` + fallback polling 60 с

```properties
monitoring.transport=ssh
monitoring.ssh.user=${WINRM_USER}
monitoring.ssh.password=${WINRM_PASSWORD}
monitoring.poll-interval-ms=15000
```

Smoke после dev-запуска (~30 с):

```sql
SELECT hostname, timestamp, cpu_percent, status FROM metric_snapshots ORDER BY timestamp DESC LIMIT 5;
```

Legacy-скрипты: `testGradWork/scripts/legacy/` (откат file ingest).

## Phase 3 (complete)

- **Level.parent** — иерархия `region → district → object → building → floor`
- **FloorSlot** — фиксированные позиции на плане этажа (`V4`/`V5` Flyway)
- **SvgSlotsImporter** — импорт из `<g id="slots">` + `data-slot-id`
- **REST** для навигации (JWT как обычно)

| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/topology/levels` | Список уровней `{id, name, levelType, parentId, background}` |
| GET | `/api/topology/levels/{id}` | Уровень + nodes/edges/floors + breadcrumbs |
| GET | `/api/topology/breadcrumbs/{id}` | Цепочка от корня до уровня |
| GET | `/api/floors/{floorId}/slots` | Слоты с координатами и привязанными станциями |
| PUT | `/api/floors/{floorId}/slots/{slotId}/assign` | Body: `{"nodeId":"..."}` |
| POST | `/api/floors/{floorId}/slots/import` | Multipart SVG (`file`, `replace=true`) |

Demo-seed при dev-старте: `region:kam` → … → `building:gu_f1` / `building:gu_f2` (этажи здания ГУ).

На LAB-DC после деплоя: Flyway **V4–V7** (baseline остаётся на v1 для существующей БД).

## Phase 6 (complete)

### Развёртывание LAB-DC (nssm)

**Перед первым деплоем:**

```powershell
cd testGradWork\CoursePaper\Backend\scripts
.\pre-deploy.ps1              # бэкап БД + архив проекта + проверки
.\setup-lab-dc.ps1            # первичная настройка LAB-DC (nssm, SMB, firewall)
.\deploy.ps1
```

| Script | Purpose |
|--------|---------|
| `pre-deploy.ps1` | backup → checks (полный пайплайн) |
| `backup-pre-deploy.ps1` | pg_dump на LAB-DC + zip исходников → `backups/pre-deploy_*` |
| `pre-deploy-check.ps1` | env-vars, mvn test, Flyway, WinRM, SMB |
| `setup-lab-dc.ps1` | однократно: каталоги, nssm, SMB-шара |
| `deploy.ps1` | сборка jar + nssm restart |

**Однократно на LAB-DC** (от администратора):

```powershell
mkdir C:\backend, C:\backend\logs, C:\backend\backup, C:\backend-deploy
# nssm: https://nssm.cc/download → C:\Tools\nssm\nssm.exe
$nssm = "C:\Tools\nssm\nssm.exe"
$java = "C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot\bin\java.exe"
& $nssm install backend "$java" "-jar C:\backend\backend.jar --spring.profiles.active=prod"
& $nssm set backend AppDirectory C:\backend
& $nssm set backend AppStdout C:\backend\logs\backend.out.log
& $nssm set backend AppStderr C:\backend\logs\backend.err.log
& $nssm set backend AppRotateFiles 1
& $nssm set backend Start SERVICE_AUTO_START

New-SmbShare -Name "backend-deploy" -Path "C:\backend-deploy" `
    -FullAccess "LAB\Administrator","LAB\dev"
```

Machine env-vars (LAB-DEV и LAB-DC): см. `application.properties.example`.

| Profile | JDBC |
|---------|------|
| `dev` | `DB_URL` → `lab-dc.lab.local:5432/mchs_monitoring` |
| `prod` | `DB_URL` → `127.0.0.1:5432/mchs_monitoring` |

**Обновление prod с LAB-DEV:**

```powershell
cd testGradWork\CoursePaper\Backend\scripts
.\deploy.ps1                    # mvn -DskipTests package + SMB + nssm restart
.\deploy.ps1 -SkipTests:$false   # с прогоном тестов перед сборкой
```

Проверка: `Invoke-RestMethod http://lab-dc.lab.local:8083/actuator/health`

После первого деплоя с V7: `.\cleanup-legacy-topology.ps1 -ApiBase http://lab-dc.lab.local:8083`

**Откат jar:**

```powershell
Invoke-Command -ComputerName lab-dc.lab.local -ScriptBlock {
    & "C:\Tools\nssm\nssm.exe" stop backend
    Copy-Item C:\backend\backup\backend.jar.prev C:\backend\backend.jar -Force
    & "C:\Tools\nssm\nssm.exe" start backend
}
```

Docker — опционально на будущее; для диплома prod = nssm + native PostgreSQL.

### Финальная чистка

- Топология только в PostgreSQL (demo-seed / REST upsert).
- Эталон старого JSON: `testGradWork/tools/reference/data.json` (не в classpath).
- Legacy file-ingest: `testGradWork/scripts/legacy/` (`collect-metrics.ps1`, `setup-task-scheduler.ps1`).

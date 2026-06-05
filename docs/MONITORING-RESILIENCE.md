# Устойчивый мониторинг — техническая документация

Документ описывает рефакторинг сбора метрик (июнь 2026): от последовательного SSH и «дёргающегося» UI к параллельному опросу, circuit breaker и единой модели здоровья.

## 1. Исходная проблема

1. **Последовательный опрос** — `SshMetricsCollector` обходил все `station_targets` в одном потоке. ws01 с TCP timeout ~20 с задерживала обновление lab-dc/lab-dev.
2. **События UI** — полный список станций публиковался редко или в середине цикла; HTTP poll каждые 15 с попадал между хостами.
3. **Бинарный offline** — один connect-fail мог сразу помечать узел offline.
4. **Костыли** — `monitoring.ssh.skip-target-ids=ws01`, фронтовый `OFFLINE_HOLD_MS=120000`.
5. **MetricsHub** — агент установлен, OTLP не работал (gRPC UNAVAILABLE, невалидный YAML для `LAB\monitor`).

## 2. Архитектура после рефакторинга

### 2.1 Discovery (DNS → station_targets)

- `DnsZoneDiscoveryService` — обход DNS-зоны `lab.local` на lab-dc (`Get-DnsServerResourceRecord`, fallback AXFR), фильтр `192.168.10.0/24`.
- `TopologyTargetDiscoveryService` — узлы `NodeRole.DEVICE` с IP → upsert `station_targets`.
- `TargetRegistryService` — merge при `ApplicationReadyEvent` и по `@Scheduled` (`monitoring.discovery.interval-ms`); приоритет **dns > ad > topology**; lifecycle DNS-целей (`missing_discovery_cycles`, disable после 3 пропусков).
- `MetricshubConfigGeneratorService` — генерация `metricshub.yaml` из enabled `station_targets` (SSH hostname = FQDN), debounced reload агента.

### 2.2 Опрос (MetricsHub-only в dev)

- **Единственный канал опроса** — MetricsHub agent (`collectPeriod: 25s`, SSH к хостам по FQDN) → OTLP `http/protobuf` → `OtlpMetricsIngestService`.
- Backend SSH supplement **отключён** (`monitoring.metricshub.supplement-ssh=false`).
- `MonitoringPollScheduler` / `TargetPollWorker` — только при `transport=ssh` или `supplement-ssh=true` (legacy).
- `TargetPollCircuitBreaker` — учитывается в health только при `transport=ssh`.

### 2.3 Health

- `StationHealthService.resolveEffectiveStatus(StationTarget)`:
  - **online** — `lastSeenAt` свежее `stale-after-sec`
  - **stale** — между stale и offline порогами
  - **offline** — circuit open, нет `lastSeenAt`, или age ≥ `offline-after-sec`
- `MonitoringService` применяет health при выдаче `StationDto`.

### 2.4 Realtime

- `MetricsUpdatedEvent(source, stationId)` — optional station id.
- `MetricsBroadcaster`:
  - `stationId != null` → `/topic/station-updates`
  - иначе debounced `/topic/stations` (`monitoring.ws.debounce-ms`)

### 2.5 MetricsHub

- Шаблон `config/metricshub-lab.yaml.example` — otel + `${GENERATED_RESOURCES}`; resources пишет backend.
- OTLP: `http/protobuf` → `http://127.0.0.1:8083/internal/v1/metrics`.
- `HostTargetResolver` — match по `station_targets.id` / `hostname` (без hardcoded map).
- `OtlpMetricsIngestService` — CPU/RAM/disk/network + `metricshub.host.observed`, `touchLastSeen`, WS patch.
- Health: `stale-after-sec=40`, `offline-after-sec=120` (согласовано с `collectPeriod: 25s`).
- Запуск стека: **Backend → MetricsHub → Frontend** (`run-all-dev.ps1`).

## 3. Удалённые / deprecated

| Элемент | Статус |
|---------|--------|
| `SshMetricsCollector` | Удалён |
| `skip-target-ids=ws01` в dev | Убрано |
| `OFFLINE_HOLD` в `ApiMixin.vue` | Убрано |
| `pollOrder` (ws01 last) | Не нужен |

## 4. Основные классы (Backend)

```
com.example.Backend.services.monitoring.*
  TargetPollWorker
  MonitoringPollScheduler
  TargetPollCircuitBreaker
  StationHealthService

com.example.Backend.services.discovery.*
  DnsZoneDiscoveryService
  TopologyTargetDiscoveryService
  AdTargetDiscoveryService
  TargetRegistryService

com.example.Backend.services.metricshub.*
  MetricshubConfigGeneratorService
  HostTargetResolver
  OtlpMetricsIngestService

com.example.Backend.services.MetricsBroadcaster
com.example.Backend.config.MonitoringProperties
com.example.Backend.config.MonitoringExecutorConfig
```

## 5. Frontend

- `WebsocketMixin.vue` — subscribe `/topic/station-updates`
- `ApiMixin.vue` — `applyStationPatch`, без offline hold
- `LogsMixin.vue` — строки для `stale`
- `GraphMixin.vue` — online/stale для рёбер графа

## 6. Тесты

| Класс | Проверка |
|-------|----------|
| `TargetPollCircuitBreakerTest` | open/reset |
| `StationHealthServiceTest` | пороги online/stale/offline |
| `TargetPollWorkerTest` | SSH, circuit |
| `MonitoringPollSchedulerTest` | submit tasks |
| `TopologyTargetDiscoveryServiceTest` | DEVICE → targets |
| `TargetRegistryServiceTest` | upsert |
| `HostTargetResolverTest` | LAB-DC mapping |
| `MetricsBroadcasterTest` | patch vs full |
| `OtlpMetricsIngestControllerTest` | POST protobuf |

## 7. Ограничения

- Circuit breaker in-memory (сброс при рестарте JVM).
- AD требует доступный `lab-dc.lab.local:389`.
- При 100+ хостах может понадобиться per-host rate limit (не реализовано).

## 8. Smoke checklist

1. `mvn test` в Backend
2. Backend :8083 (profile dev)
3. `apply-metricshub-lab-config.ps1`
4. `run-metricshub-dev.ps1` — нет ошибки YAML, нет gRPC UNAVAILABLE к 8083
5. Frontend :8080 — логин, карта, ws01 on/off

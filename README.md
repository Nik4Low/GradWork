# GradWork — MCHS Monitoring (курсовой проект)

Визуализация топологии сети МЧС: Spring Boot backend, Vue 3 frontend, PostgreSQL, динамический мониторинг lab-хостов через **DNS discovery** + централизованный **MetricsHub** (OTLP-only, без дублирования SSH на backend).

Репозиторий: [github.com/Nik4Low/GradWork](https://github.com/Nik4Low/GradWork)

## Структура проекта

```
testGradWork/
├── CoursePaper/Backend/     # Spring Boot 3.5, API, Flyway, мониторинг
├── frontend/                # Vue 3 + Vite, v-network-graph
├── tools/reference/         # Справочные материалы
└── scripts/                 # Общие smoke-скрипты (если есть)
```

## Быстрый старт (LAB-DEV)

### 1. Переменные окружения (Machine)

См. [`CoursePaper/Backend/application.properties.example`](CoursePaper/Backend/application.properties.example):

- `DB_URL`, `DB_USER`, `DB_PASSWORD`
- `JWT_SECRET`, `ENCRYPTION_KEY`
- `WINRM_USER`, `WINRM_PASSWORD` (SSH / MetricsHub / LDAP)

### 2. Запуск всего стека (3 окна)

```powershell
cd CoursePaper\Backend\scripts
.\run-all-dev.ps1
```

Порядок: Backend (8083) → пауза discovery → MetricsHub (31888) → Frontend (8080).

**Prerequisites:** на lab-dev доступ к DNS zone walk на lab-dc (`Get-DnsServerResourceRecord`), Machine env `WINRM_USER` / `WINRM_PASSWORD`.

| Сервис | URL |
|--------|-----|
| UI | http://localhost:8080 |
| API | http://localhost:8083 |
| MetricsHub UI | https://localhost:31888 |
| Логин | admin / admin123 |

### 3. Отдельно

```powershell
# Backend
cd CoursePaper\Backend
mvn test
mvn spring-boot:run "-Dspring-boot.run.profiles=dev"

# Frontend
cd frontend\scripts
.\run-frontend.ps1

# MetricsHub (после apply-metricshub-lab-config.ps1)
cd CoursePaper\Backend\scripts
.\apply-metricshub-lab-config.ps1
.\run-metricshub-dev.ps1
```

**OTLP:** backend должен быть на 8083 **до** старта агента. В yaml только `http/protobuf`, не gRPC.

---

## Проблема и решение (устойчивый мониторинг)

### Было

- Последовательный SSH-опрос: одна недоступная станция (ws01) блокировала цикл ~20 с на TCP timeout.
- UI мигал online/offline; метрики приходили «обрывками».
- Костыли: `skip-target-ids`, 120 с hold offline на фронте.

### Стало

| Компонент | Назначение |
|-----------|------------|
| `MonitoringPollScheduler` + пул потоков | Параллельный опрос каждой цели из `station_targets` |
| `TargetPollCircuitBreaker` | После 3 connect-fail — редкий probe, не нагрузка на мёртвый хост |
| `StationHealthService` | Единый статус API/UI: `online` / `stale` / `offline` по `lastSeenAt` |
| `DnsZoneDiscoveryService` | A-записи `lab.local` в подсети 192.168.10.0/24 |
| `TargetRegistryService` | Merge dns + topology → `station_targets`, lifecycle disable |
| `MetricshubConfigGeneratorService` | Динамический `metricshub.yaml` (FQDN, не IP) |
| `MetricsBroadcaster` | WS patch `/topic/station-updates` + debounced `/topic/stations` |
| MetricsHub OTLP | Единственный канал опроса → `POST /internal/v1/metrics` |

```mermaid
flowchart LR
  subgraph discovery
    Topo[Topology DEVICE]
    AD[AD optional]
    Registry[TargetRegistryService]
    ST[(station_targets)]
    Topo --> Registry --> ST
    AD --> Registry
  end
  subgraph poll
    Sched[Scheduler] --> Pool[Pool] --> Worker[TargetPollWorker]
    Worker --> SSH[SSH]
  end
  subgraph ui
    Worker --> Health[StationHealthService]
    Health --> WS[WebSocket]
  end
  ST --> Sched
```

Подробнее: [`docs/MONITORING-RESILIENCE.md`](docs/MONITORING-RESILIENCE.md).

---

## Ключевая конфигурация

| Property | Default | Смысл |
|----------|---------|--------|
| `monitoring.poll.pool-size` | 8 | Параллельные опросы |
| `monitoring.ssh.connect-timeout-sec` | 5 | TCP connect |
| `monitoring.ssh.command-timeout-sec` | 25 | PowerShell на хосте |
| `monitoring.health.stale-after-sec` | 40 | Нет данных → stale |
| `monitoring.health.offline-after-sec` | 120 | Нет данных → offline |
| `monitoring.discovery.dns.enabled` | true (dev) | DNS zone walk lab.local |
| `monitoring.metricshub.supplement-ssh` | false | Без backend SSH |
| `monitoring.circuit.failure-threshold` | 3 | Открыть circuit |
| `monitoring.circuit.open-duration-sec` | 300 | Длительность open |
| `monitoring.discovery.interval-ms` | 300000 | Sync station_targets |
Dev profile: `monitoring.transport=metricshub`, `supplement-ssh=false`, `discovery.dns.enabled=true`, `discovery.ad.enabled=false`.

---

## Проверенные сценарии (lab)

- **lab-dc / lab-dev** online при выключенной ws01 — UI стабилен, без блокировки цикла.
- **Включение ws01** — станция сразу переходит в **online**, patch по WebSocket.
- **MetricsHub** — yaml с `'LAB\monitor'` (одинарные кавычки), OTLP http/protobuf.

---

## Тесты

```powershell
cd CoursePaper\Backend
mvn test
```

65+ unit/MockMvc тестов (circuit breaker, health, discovery, OTLP, broadcaster).

---

## Документация по модулям

- [Backend README](CoursePaper/Backend/README.md) — API, Flyway, MetricsHub, фазы разработки
- [Frontend README](frontend/README.md) — Vite, mixins, WS
- [Monitoring (подробно)](docs/MONITORING-RESILIENCE.md)

---

## Стек

- Java 21, Spring Boot 3.5, PostgreSQL 16, Flyway
- Vue 3, Vite, STOMP/SockJS
- MetricsHub Community 3.9, OpenSSH + PowerShell на Windows-хостах
- [MetricsHub](https://github.com/metricshub/metricshub) (community edition)

## Автор

Курсовая работа — репозиторий [Nik4Low/GradWork](https://github.com/Nik4Low/GradWork).

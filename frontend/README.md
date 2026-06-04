# WebApp-for-MCHS (frontend)

Vue 3 SPA (Options API) на **Vite**: Single File Components (`.vue`), без `window.App` и plain JS-модулей приложения.

## Быстрый старт (LAB-DEV)

Нужны **два** процесса:

| Что | Команда | URL в браузере |
|-----|---------|----------------|
| Backend (API) | `Backend\scripts\run-dev.ps1` | **не открывать** `:8083` в браузере |
| Frontend (UI) | `frontend\scripts\run-frontend.ps1` | **http://localhost:8080** |

```powershell
# Терминал 1
cd testGradWork\CoursePaper\Backend\scripts
.\run-dev.ps1

# Терминал 2
cd testGradWork\frontend\scripts
.\run-frontend.ps1
```

При первом запуске `run-frontend.ps1` выполнит `npm install`.  
Откройте **http://localhost:8080** — логин `admin` / `admin123`.

API и WebSocket проксируются через Vite (`/api` → `:8083`, `/ws` → `:8083`).

### Сборка production

```powershell
cd testGradWork\frontend
npm run build
npm run preview
```

## Структура

```
index.html              # Точка входа Vite
vite.config.js
.env.development        # VITE_* переменные (без хардкода URL)
src/
  main.js               # Монтирование Vue (единственный bootstrap .js)
  App.vue               # Корневой компонент (шаблон + Options API)
  mixins/               # Логика как Vue mixins (.vue, Options API)
    ApiMixin.vue
    LayersMixin.vue
    GraphMixin.vue
    ...
style.css
js/layers/              # SVG-фоны (статические ассеты)
fonts/
```

## Конфигурация

Параметры в `.env.development` / `.env.production`:

- `VITE_API_BASE` — базовый URL API (по умолчанию `/api`)
- `VITE_WS_URL` — WebSocket (по умолчанию `/ws`)
- `VITE_ROOT_LEVEL_ID` — корневой уровень карты

## Примечание по расположению

Канонический каталог фронтенда: `testGradWork/frontend/`.  
Копия `_v_alias/` в корне репозитория (если есть) — устаревший дубликат; используйте `frontend/`.

## SVG-слои и иерархия (Phase 3 + 5)

Цепочка навигации: **край → район → НП → объект → здание → этаж**.

| Папка | Уровень | Пример файла |
|-------|---------|--------------|
| `layers/kam_districts.svg` | region | карта края |
| `layers/dist_layers/` | district | `elizovsky.svg` |
| `layers/local_layers/` | settlement | `petropavlovsk.svg` |
| `layers/floor_layers/` | floor (этаж здания) | `GU_1F.svg`, `P85_-1F.svg`, `Vulcannaya2F.svg` |

**Phase 5 (frontend, complete):** `js/app/layers.js` — навигация по API (`/topology/tree`, `/topology/levels/{id}`, `/floors/{id}`), drill-down по `childLayer`/`targetLevelId`, SVG-фон, выбор этажа здания, breadcrumbs, закладки, дерево с фильтром «здания с устройствами». Legacy `GET /api/topology` на фронте не используется.

Именование этажей: `{объект}_{номер}F.svg` (напр. `PCH2_2F`, `P85_-1F`). В БД `Level.background` = `floor_layers/GU_1F.svg`.

Для импорта слотов (Phase 3.3) в SVG этажа позже добавится `<g id="slots">` с `data-slot-id` — пока в файлах `floor_layers/` слотов нет.


Ранее в README упоминались `js/main.js`, `js/components/core_methods.js` — в текущей версии логика в `js/app/*.js`.

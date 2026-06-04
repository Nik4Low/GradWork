/** Масштаб координат плана этажа относительно сохранённых в БД позиций */
export const FLOOR_COORD_SCALE = 1.5;

/** Соотношение сторон типового SVG плана (GU_2F: 2904×1409) */
const FLOOR_PLAN_ASPECT = 2904 / 1409;

/** Базовый размер плана в координатах графа (до FLOOR_COORD_SCALE), центр в (0,0) */
export const FLOOR_PLAN_BASE_WIDTH = 400;
export const FLOOR_PLAN_BASE_HEIGHT = FLOOR_PLAN_BASE_WIDTH / FLOOR_PLAN_ASPECT;

export function isFloorViewMode(viewMode) {
  return viewMode === "floor";
}

export function getFloorPlanBounds() {
  const w = FLOOR_PLAN_BASE_WIDTH * FLOOR_COORD_SCALE;
  const h = FLOOR_PLAN_BASE_HEIGHT * FLOOR_COORD_SCALE;
  return { x: -w / 2, y: -h / 2, width: w, height: h };
}

export function scaleFloorCoord(value) {
  const n = Number(value);
  if (!Number.isFinite(n)) return value;
  return n * FLOOR_COORD_SCALE;
}

export function unscaleFloorCoord(value) {
  const n = Number(value);
  if (!Number.isFinite(n)) return value;
  return n / FLOOR_COORD_SCALE;
}

export function scaleFloorLayouts(layouts) {
  const out = {};
  const src = layouts || {};
  Object.keys(src).forEach((id) => {
    const p = src[id];
    if (!p || p.x == null || p.y == null) return;
    out[id] = { x: scaleFloorCoord(p.x), y: scaleFloorCoord(p.y) };
  });
  return out;
}

export function unscaleFloorPosition(pos) {
  if (!pos || pos.x == null || pos.y == null) return pos;
  return { x: unscaleFloorCoord(pos.x), y: unscaleFloorCoord(pos.y) };
}

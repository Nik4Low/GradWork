/** Font Awesome 6 Free (solid) — локальные SVG из frontend/fonts */

export const FA_FONT_FAMILY = "Font Awesome 6 Free";

export const FA_SVG_BASE = "/fonts/fontawesome-free-6.7.2-web/svgs/solid";

/** Подпись устройства на светлом плане этажа */
export const DEFAULT_DEVICE_LABEL_COLOR = "#1B263B";

const LIGHT_LABEL_COLORS = new Set(["#fff", "#ffffff", "white", ""]);

export function resolveDeviceLabelColor(node) {
  const c = (node && (node.labelColor || node.fontColor)) || "";
  const t = String(c).trim().toLowerCase();
  if (LIGHT_LABEL_COLORS.has(t)) return DEFAULT_DEVICE_LABEL_COLOR;
  return c;
}

export const DEVICE_ICON_PRESETS = [

  { id: "server", label: "Сервер", char: "\uf233", svg: "server.svg" },

  { id: "desktop", label: "ПК", char: "\uf390", svg: "desktop.svg" },

  { id: "laptop", label: "Ноутбук", char: "\uf109", svg: "laptop.svg" },

  { id: "display", label: "Монитор", char: "\ue163", svg: "display.svg" },

  { id: "database", label: "БД", char: "\uf1c0", svg: "database.svg" },

  { id: "network", label: "Сеть", char: "\uf6ff", svg: "network-wired.svg" },

  { id: "router", label: "Маршрутизатор", char: "\uf6ff", svg: "route.svg" },

  { id: "wifi", label: "Wi‑Fi", char: "\uf1eb", svg: "wifi.svg" },

  { id: "print", label: "Принтер", char: "\uf02f", svg: "print.svg" },

  { id: "shield", label: "Защита", char: "\uf132", svg: "shield-halved.svg" },

  { id: "building", label: "Здание", char: "\uf1ad", svg: "building.svg" },

  { id: "sitemap", label: "Схема", char: "\uf0e8", svg: "sitemap.svg" },

  { id: "hdd", label: "Диск", char: "\uf0a0", svg: "hard-drive.svg" },

  { id: "cloud", label: "Облако", char: "\uf0c2", svg: "cloud.svg" },

  { id: "plug", label: "Питание", char: "\uf1e6", svg: "plug.svg" },

  { id: "phone", label: "Телефон", char: "\uf095", svg: "phone.svg" },

];



const BY_DEVICE_TYPE = {

  server: "server",

  workstation: "desktop",

  router: "router",

  switch: "network",

  printer: "print",

};



export function defaultIconForDeviceType(deviceType) {

  const key = (deviceType || "").toLowerCase();

  const id = BY_DEVICE_TYPE[key] || "desktop";

  const preset = DEVICE_ICON_PRESETS.find((p) => p.id === id);

  return preset ? preset.char : DEVICE_ICON_PRESETS[1].char;

}



export function presetForChar(char) {

  if (!char) return null;

  return DEVICE_ICON_PRESETS.find((p) => p.char === char) || null;

}



export function svgUrlForPreset(preset) {

  if (!preset || !preset.svg) return "";

  return `${FA_SVG_BASE}/${preset.svg}`;

}



export function svgUrlForChar(char) {

  return svgUrlForPreset(presetForChar(char));

}



export function resolveDeviceIcon(node) {

  if (!node) return "";

  if (node.hideIcon) return "";

  if (node.icon) return node.icon;

  return defaultIconForDeviceType(node.deviceType);

}



export function resolveDeviceIconSvg(node) {

  if (!node || node.hideIcon) return "";

  const char = resolveDeviceIcon(node);

  return svgUrlForChar(char);

}



export function iconPresetByChar(char) {

  return presetForChar(char);

}



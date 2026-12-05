import { reactive } from 'vue';

export const ui = reactive({
  activeTab: 'doc',
  docsDirty: 0,
  ticketsDirty: 0,
  logs: [],
  toast: null,
});

let toastTimer = null;

export function log(message) {
  const time = new Date().toLocaleTimeString('zh-CN', { hour12: false });
  ui.logs.push(`[${time}] ${message}`);
  if (ui.logs.length > 40) {
    ui.logs.splice(0, ui.logs.length - 40);
  }
}

export function toast(message, type = 'info') {
  ui.toast = { message, type, key: Date.now() };
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    ui.toast = null;
  }, 3600);
}

export function clearLogs() {
  ui.logs.splice(0, ui.logs.length);
}

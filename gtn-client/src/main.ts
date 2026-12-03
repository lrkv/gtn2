import { connectEvents, fetchTimetable, uploadTimetable } from './api';
import { ModelClock } from './clock';
import { formatTime, type Timetable } from './model';
import { GrafikonRenderer, type Viewport } from './renderer';

const FOLLOW_ANCHOR = 0.25;
const ROUTE_KEY = 'gtn.route';

const $ = <T extends HTMLElement>(id: string) => document.getElementById(id) as T;
const canvas = $<HTMLCanvasElement>('grafikon');
const routeSelect = $<HTMLSelectElement>('route-select');
const spanSelect = $<HTMLSelectElement>('span-select');
const followBox = $<HTMLInputElement>('follow');
const uploadInput = $<HTMLInputElement>('upload');
const clockEl = $('clock');
const connectionEl = $('connection');
const nameEl = $('timetable-name');
const messageEl = $('message');

const renderer = new GrafikonRenderer(canvas);
const clock = new ModelClock();
let timetable: Timetable | null = null;
const view: Viewport = { start: 12 * 3600, span: Number(spanSelect.value) };
let dirty = true;

function showMessage(text: string | null): void {
  messageEl.hidden = !text;
  messageEl.textContent = text ?? '';
}

async function loadTimetable(): Promise<void> {
  try {
    timetable = await fetchTimetable();
  } catch (e) {
    showMessage(`Grafikon nelze načíst: ${(e as Error).message}`);
    return;
  }
  if (!timetable) {
    nameEl.textContent = '—';
    showMessage('Na serveru není načten žádný grafikon. Nahrajte soubor .gtm.');
    return;
  }
  showMessage(timetable.routes.length ? null : 'Grafikon neobsahuje žádnou trať.');
  nameEl.textContent = timetable.name;

  const saved = readSetting(ROUTE_KEY);
  routeSelect.innerHTML = '';
  for (const route of timetable.routes) {
    const option = new Option(route.name, route.id);
    routeSelect.add(option);
  }
  if (saved && timetable.routes.some((r) => r.id === saved)) routeSelect.value = saved;
  applyRoute();
}

function applyRoute(): void {
  const route = timetable?.routes.find((r) => r.id === routeSelect.value);
  if (timetable && route) {
    renderer.setData(timetable, route);
    writeSetting(ROUTE_KEY, route.id);
  }
  dirty = true;
}

let lastFrame = 0;
function frame(ts: number): void {
  const following = followBox.checked && clock.isKnown;
  // při sledování času stačí ~10 snímků za sekundu
  if (dirty || (following && ts - lastFrame > 100) || ts - lastFrame > 1000) {
    const now = clock.isKnown ? clock.now() : null;
    if (following && now !== null) {
      view.start = now - view.span * FOLLOW_ANCHOR;
    }
    renderer.render(view, now);
    clockEl.textContent = now !== null ? formatTime(now) : '--:--:--';
    lastFrame = ts;
    dirty = false;
  }
  requestAnimationFrame(frame);
}

function setSpan(span: number, anchorX?: number): void {
  const anchor = anchorX ?? FOLLOW_ANCHOR;
  const anchorTime = view.start + view.span * anchor;
  view.span = Math.min(24 * 3600, Math.max(600, span));
  view.start = anchorTime - view.span * anchor;
  dirty = true;
}

function stopFollowing(): void {
  if (followBox.checked) followBox.checked = false;
}

spanSelect.addEventListener('change', () => setSpan(Number(spanSelect.value)));
followBox.addEventListener('change', () => { dirty = true; });
routeSelect.addEventListener('change', applyRoute);

let drag: { x: number; start: number } | null = null;
canvas.addEventListener('pointerdown', (e) => {
  drag = { x: e.clientX, start: view.start };
  canvas.setPointerCapture(e.pointerId);
  canvas.classList.add('dragging');
});
canvas.addEventListener('pointermove', (e) => {
  if (!drag) return;
  const dt = ((e.clientX - drag.x) / renderer.plotWidth) * view.span;
  if (Math.abs(e.clientX - drag.x) > 3) stopFollowing();
  view.start = drag.start - dt;
  dirty = true;
});
const endDrag = () => {
  drag = null;
  canvas.classList.remove('dragging');
};
canvas.addEventListener('pointerup', endDrag);
canvas.addEventListener('pointercancel', endDrag);

canvas.addEventListener('wheel', (e) => {
  e.preventDefault();
  if (e.ctrlKey) {
    const rect = canvas.getBoundingClientRect();
    const rel = Math.min(1, Math.max(0, (e.clientX - rect.left - 150) / renderer.plotWidth));
    setSpan(view.span * (e.deltaY > 0 ? 1.2 : 1 / 1.2), followBox.checked ? undefined : rel);
  } else {
    stopFollowing();
    view.start += ((e.deltaY + e.deltaX) / renderer.plotWidth) * view.span;
    dirty = true;
  }
}, { passive: false });

uploadInput.addEventListener('change', async () => {
  const file = uploadInput.files?.[0];
  uploadInput.value = '';
  if (!file) return;
  try {
    await uploadTimetable(file); 
  } catch (e) {
    alertMessage(`Nahrání se nezdařilo: ${(e as Error).message}`);
  }
});

function alertMessage(text: string): void {
  showMessage(text);
  setTimeout(() => showMessage(null), 5000);
}

new ResizeObserver(() => {
  renderer.resize();
  dirty = true;
}).observe(canvas);

connectEvents(
  (msg) => {
    if (msg.type === 'clock') {
      clock.update(msg);
    } else if (msg.type === 'timetable') {
      void loadTimetable();
    }
  },
  (connected) => {
    connectionEl.textContent = connected ? 'připojeno' : 'odpojeno';
    connectionEl.classList.toggle('ok', connected);
    if (connected) void loadTimetable();
  },
);

function readSetting(key: string): string | null {
  try { return localStorage.getItem(key); } catch { return null; }
}
function writeSetting(key: string, value: string): void {
  try { localStorage.setItem(key, value); } catch { /* nevadí */ }
}

renderer.resize();
void loadTimetable(); 
requestAnimationFrame(frame);

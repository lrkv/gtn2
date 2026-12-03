import { timeRange, trainPolylines, type TrainPoint } from './geometry';
import { DAY, formatTime, type LineStyle, type Route, type Station, type Timetable, type TrainType } from './model';

export interface Viewport {
  start: number;
  span: number;
}

interface PreparedTrain {
  name: string;
  color: string;
  dash: number[];
  lines: { points: TrainPoint[]; from: number; to: number }[];
}

const MARGIN = { left: 150, right: 16, top: 30, bottom: 14 };
const COLORS = {
  grid: '#eceef1',
  gridMajor: '#c9ced6',
  station: '#5b6470',
  stop: '#b3bac4',
  text: '#1d2024',
  muted: '#6b7280',
  past: 'rgba(120, 130, 145, 0.07)',
  now: '#d92626',
};

export class GrafikonRenderer {
  private readonly ctx: CanvasRenderingContext2D;
  private route: Route | null = null;
  private stations = new Map<string, Station>();
  private trains: PreparedTrain[] = [];
  private width = 0;
  private height = 0;

  constructor(private readonly canvas: HTMLCanvasElement) {
    const ctx = canvas.getContext('2d');
    if (!ctx) throw new Error('Canvas 2D not supported');
    this.ctx = ctx;
  }

  setData(timetable: Timetable, route: Route): void {
    this.route = route;
    this.stations = new Map(timetable.stations.map((s) => [s.id, s]));
    const types = new Map<string, TrainType>(timetable.trainTypes.map((t) => [t.id, t]));
    this.trains = timetable.trains
      .map((train) => {
        const type = train.typeId ? types.get(train.typeId) : undefined;
        return {
          name: train.name || train.number,
          color: type?.color ?? '#000000',
          dash: dashPattern(type?.lineStyle ?? 'SOLID'),
          lines: trainPolylines(route, train).map((points) => {
            const [from, to] = timeRange(points);
            return { points, from, to };
          }),
        };
      })
      .filter((t) => t.lines.length > 0);
  }

  resize(): void {
    const dpr = window.devicePixelRatio || 1;
    const rect = this.canvas.getBoundingClientRect();
    this.width = rect.width;
    this.height = rect.height;
    this.canvas.width = Math.round(rect.width * dpr);
    this.canvas.height = Math.round(rect.height * dpr);
    this.ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  get plotWidth(): number {
    return Math.max(1, this.width - MARGIN.left - MARGIN.right);
  }

  render(view: Viewport, now: number | null): void {
    const ctx = this.ctx;
    ctx.clearRect(0, 0, this.width, this.height);
    if (!this.route) return;

    const x = (t: number) => MARGIN.left + ((t - view.start) / view.span) * this.plotWidth;
    const plotH = Math.max(1, this.height - MARGIN.top - MARGIN.bottom);
    const len = this.route.length || 1;
    const y = (pos: number) => MARGIN.top + (pos / len) * plotH;

    if (now !== null) {
      const nowX = this.nearestX(now, view, x);
      if (nowX > MARGIN.left) {
        ctx.fillStyle = COLORS.past;
        ctx.fillRect(MARGIN.left, MARGIN.top, Math.min(nowX, this.width - MARGIN.right) - MARGIN.left, plotH);
      }
    }

    this.drawTimeGrid(view, x, plotH);
    this.drawStations(y);

    ctx.save();
    ctx.beginPath();
    ctx.rect(MARGIN.left, MARGIN.top - 2, this.plotWidth, plotH + 4);
    ctx.clip();
    this.drawTrains(view, x, y);
    ctx.restore();

    if (now !== null) this.drawNow(now, view, x, plotH);
  }

  private drawTimeGrid(view: Viewport, x: (t: number) => number, plotH: number): void {
    const ctx = this.ctx;
    const minor = minorStep(view.span, this.plotWidth);
    const labelEvery = minor <= 120 ? 600 : minor <= 600 ? 1800 : 3600;
    const first = Math.floor(view.start / minor) * minor;

    ctx.font = '12px system-ui, sans-serif';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'bottom';
    for (let t = first; t <= view.start + view.span; t += minor) {
      const px = Math.round(x(t)) + 0.5;
      if (px < MARGIN.left) continue;
      const major = t % 3600 === 0;
      ctx.strokeStyle = major ? COLORS.gridMajor : COLORS.grid;
      ctx.lineWidth = major ? 1.2 : 1;
      ctx.beginPath();
      ctx.moveTo(px, MARGIN.top);
      ctx.lineTo(px, MARGIN.top + plotH);
      ctx.stroke();
      if (t % labelEvery === 0) {
        ctx.fillStyle = major ? COLORS.text : COLORS.muted;
        ctx.font = major ? '600 12px system-ui, sans-serif' : '12px system-ui, sans-serif';
        ctx.fillText(major ? formatTime(t, false) : String(Math.floor((((t % DAY) + DAY) % DAY) / 60) % 60), px, MARGIN.top - 6);
      }
    }
  }

  private drawStations(y: (pos: number) => number): void {
    const ctx = this.ctx;
    const route = this.route!;
    ctx.textAlign = 'right';
    ctx.textBaseline = 'middle';
    for (const rs of route.stations) {
      const station = this.stations.get(rs.stationId);
      if (!station) continue;
      const py = Math.round(y(rs.position)) + 0.5;
      const isStation = station.kind === 'STATION';
      ctx.strokeStyle = isStation ? COLORS.station : COLORS.stop;
      ctx.lineWidth = isStation ? 1.5 : 1;
      ctx.setLineDash(isStation ? [] : [4, 4]);
      ctx.beginPath();
      ctx.moveTo(MARGIN.left, py);
      ctx.lineTo(this.width - MARGIN.right, py);
      ctx.stroke();
      ctx.setLineDash([]);

      ctx.fillStyle = isStation ? COLORS.text : COLORS.muted;
      ctx.font = isStation ? '600 13px system-ui, sans-serif' : '12px system-ui, sans-serif';
      ctx.fillText(truncate(ctx, station.name, MARGIN.left - 16), MARGIN.left - 8, py);
    }
  }

  private drawTrains(view: Viewport, x: (t: number) => number, y: (pos: number) => number): void {
    const ctx = this.ctx;
    const viewEnd = view.start + view.span;
    const offsets = [-DAY, 0, DAY];
    ctx.lineJoin = 'round';
    ctx.lineCap = 'round';

    for (const train of this.trains) {
      for (const offset of offsets) {
        for (const line of train.lines) {
          if (line.to + offset < view.start || line.from + offset > viewEnd) continue;
          ctx.strokeStyle = train.color;
          ctx.lineWidth = 2;
          ctx.setLineDash(train.dash);
          ctx.beginPath();
          line.points.forEach((p, i) => {
            const px = x(p.t + offset);
            const py = y(p.pos);
            if (i === 0) ctx.moveTo(px, py);
            else ctx.lineTo(px, py);
          });
          ctx.stroke();
          ctx.setLineDash([]);
          this.drawTrainLabel(train, line.points, offset, x, y);
        }
      }
    }
  }

  private drawTrainLabel(
    train: PreparedTrain,
    points: TrainPoint[],
    offset: number,
    x: (t: number) => number,
    y: (pos: number) => number,
  ): void {
    const ctx = this.ctx;
    ctx.font = '11px system-ui, sans-serif';
    const need = ctx.measureText(train.name).width + 12;
    type Seg = { x1: number; y1: number; x2: number; y2: number; len: number };
    let sloped: Seg | null = null;
    let level: Seg | null = null;
    for (let i = 1; i < points.length; i++) {
      const a = points[i - 1];
      const b = points[i];
      const x1 = x(a.t + offset), y1 = y(a.pos), x2 = x(b.t + offset), y2 = y(b.pos);
      // jen viditelná část úseku – popisek se nesmí ztratit za okrajem
      const cx1 = Math.max(x1, MARGIN.left), cx2 = Math.min(x2, this.width - MARGIN.right);
      if (cx2 <= cx1) continue;
      const k1 = x2 === x1 ? 0 : (cx1 - x1) / (x2 - x1), k2 = x2 === x1 ? 1 : (cx2 - x1) / (x2 - x1);
      const sy1 = y1 + (y2 - y1) * k1, sy2 = y1 + (y2 - y1) * k2;
      const seg = { x1: cx1, y1: sy1, x2: cx2, y2: sy2, len: Math.hypot(cx2 - cx1, sy2 - sy1) };
      if (a.pos === b.pos) {
        if (!level || seg.len > level.len) level = seg;
      } else if (!sloped || seg.len > sloped.len) {
        sloped = seg;
      }
    }
    const best = sloped && sloped.len >= need ? sloped : level && level.len >= need ? level : null;
    if (!best) return;

    let angle = Math.atan2(best.y2 - best.y1, best.x2 - best.x1);
    if (angle > Math.PI / 2) angle -= Math.PI;
    if (angle < -Math.PI / 2) angle += Math.PI;
    ctx.save();
    ctx.translate((best.x1 + best.x2) / 2, (best.y1 + best.y2) / 2);
    ctx.rotate(angle);
    ctx.textAlign = 'center';
    ctx.textBaseline = 'bottom';
    ctx.fillStyle = train.color;
    ctx.fillText(train.name, 0, -3);
    ctx.restore();
  }

  private drawNow(now: number, view: Viewport, x: (t: number) => number, plotH: number): void {
    const px = this.nearestX(now, view, x);
    if (px < MARGIN.left || px > this.width - MARGIN.right) return;
    const ctx = this.ctx;
    ctx.strokeStyle = COLORS.now;
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(px, MARGIN.top - 2);
    ctx.lineTo(px, MARGIN.top + plotH);
    ctx.stroke();
    const label = formatTime(now);
    ctx.font = '600 12px system-ui, sans-serif';
    const w = ctx.measureText(label).width + 10;
    ctx.fillStyle = COLORS.now;
    ctx.fillRect(px - w / 2, 4, w, 18);
    ctx.fillStyle = '#fff';
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    ctx.fillText(label, px, 13);
  }

  private nearestX(now: number, view: Viewport, x: (t: number) => number): number {
    const center = view.start + view.span / 2;
    const t = now + Math.round((center - now) / DAY) * DAY;
    return x(t);
  }
}

function dashPattern(style: LineStyle): number[] {
  switch (style) {
    case 'DASH': return [8, 5];
    case 'DASH_AND_DOT': return [8, 4, 2, 4];
    case 'DOT': return [2, 4];
    default: return [];
  }
}

function minorStep(span: number, width: number): number {
  const steps = [60, 120, 300, 600, 900, 1800, 3600];
  for (const s of steps) {
    if ((s / span) * width >= 12) return s;
  }
  return 3600;
}

function truncate(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string {
  if (ctx.measureText(text).width <= maxWidth) return text;
  let t = text;
  while (t.length > 1 && ctx.measureText(t + '…').width > maxWidth) t = t.slice(0, -1);
  return t + '…';
}

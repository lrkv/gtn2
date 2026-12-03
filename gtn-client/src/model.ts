export type StationKind = 'STATION' | 'STOP' | 'OTHER';
export type LineStyle = 'SOLID' | 'DASH' | 'DASH_AND_DOT' | 'DOT';

export interface Station {
  id: string;
  name: string;
  abbr: string;
  kind: StationKind;
  tracks: string[];
}

export interface RouteStation {
  stationId: string;
  position: number;
}

export interface Route {
  id: string;
  name: string;
  stations: RouteStation[];
  length: number;
}

export interface TrainType {
  id: string;
  abbr: string;
  name: string;
  color: string;
  lineStyle: LineStyle;
}

export interface TrainStop {
  stationId: string;
  track: string | null;
  arrival: number;
  departure: number;
}

export interface Train {
  id: string;
  number: string;
  name: string;
  typeId: string | null;
  path: TrainStop[];
}

export interface Timetable {
  name: string;
  scale: string | null;
  timeScale: number;
  stations: Station[];
  routes: Route[];
  trainTypes: TrainType[];
  trains: Train[];
}

export const DAY = 24 * 3600;

export function formatTime(seconds: number, withSeconds = true): string {
  const t = ((Math.floor(seconds) % DAY) + DAY) % DAY;
  const h = Math.floor(t / 3600);
  const m = Math.floor(t / 60) % 60;
  const s = t % 60;
  const mm = String(m).padStart(2, '0');
  return withSeconds ? `${h}:${mm}:${String(s).padStart(2, '0')}` : `${h}:${mm}`;
}

import type { ClockMessage } from './clock';
import type { Timetable } from './model';

export interface TimetableChangedMessage {
  type: 'timetable';
  name: string;
}

export type ServerMessage = ClockMessage | TimetableChangedMessage;

export async function fetchTimetable(): Promise<Timetable | null> {
  const res = await fetch('/api/timetable');
  if (res.status === 404) return null;
  if (!res.ok) throw new Error(`GET /api/timetable: ${res.status}`);
  return (await res.json()) as Timetable;
}

export async function uploadTimetable(file: File): Promise<void> {
  const form = new FormData();
  form.append('file', file);
  const res = await fetch('/api/timetable', { method: 'POST', body: form });
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new Error(body.error ?? `Upload failed: ${res.status}`);
  }
}

export function connectEvents(
  onMessage: (msg: ServerMessage) => void,
  onStatus: (connected: boolean) => void,
): void {
  const url = `${location.protocol === 'https:' ? 'wss' : 'ws'}://${location.host}/ws`;
  const open = () => {
    const ws = new WebSocket(url);
    ws.onopen = () => onStatus(true);
    ws.onmessage = (e) => {
      try {
        onMessage(JSON.parse(e.data) as ServerMessage);
      } catch (err) {
        console.warn('Invalid message', err);
      }
    };
    ws.onclose = () => {
      onStatus(false);
      setTimeout(open, 2000);
    };
    ws.onerror = () => ws.close();
  };
  open();
}

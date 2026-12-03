import { DAY } from './model';

export interface ClockMessage {
  type: 'clock';
  time: number;
  speed: number;
  running: boolean;
  serverMillis: number;
}

export class ModelClock {
  private time = 0;
  private speed = 1;
  private running = false;
  private receivedAt = performance.now();
  private known = false;

  update(msg: ClockMessage): void {
    this.time = msg.time;
    this.speed = msg.speed;
    this.running = msg.running;
    this.receivedAt = performance.now();
    this.known = true;
  }

  get isKnown(): boolean {
    return this.known;
  }

  get isRunning(): boolean {
    return this.running;
  }

  now(): number {
    if (!this.running) return this.time;
    const elapsed = (performance.now() - this.receivedAt) / 1000;
    return (this.time + elapsed * this.speed) % DAY;
  }
}

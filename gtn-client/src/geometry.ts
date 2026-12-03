import type { Route, Train } from './model';

export interface TrainPoint {
  t: number;
  pos: number;
}

export function trainPolylines(route: Route, train: Train): TrainPoint[][] {
  const index = new Map<string, number>();
  route.stations.forEach((s, i) => index.set(s.stationId, i));

  const result: TrainPoint[][] = [];
  let current: TrainPoint[] = [];
  let lastIndex = -1;

  const flush = () => {
    if (current.length >= 2) result.push(current);
    current = [];
  };

  for (const stop of train.path) {
    const i = index.get(stop.stationId);
    if (i === undefined) {
      flush();
      lastIndex = -1;
      continue;
    }
    if (lastIndex >= 0 && Math.abs(i - lastIndex) !== 1) {
      flush();
    }
    const pos = route.stations[i].position;
    current.push({ t: stop.arrival, pos });
    if (stop.departure > stop.arrival) {
      current.push({ t: stop.departure, pos });
    }
    lastIndex = i;
  }
  flush();
  return result;
}

export function timeRange(line: TrainPoint[]): [number, number] {
  return [line[0].t, line[line.length - 1].t];
}

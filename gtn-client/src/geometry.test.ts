import { describe, expect, it } from 'vitest';
import { trainPolylines } from './geometry';
import type { Route, Train } from './model';

const route: Route = {
  id: 'r',
  name: '256',
  length: 300,
  stations: [
    { stationId: 'A', position: 0 },
    { stationId: 'B', position: 100 },
    { stationId: 'C', position: 300 },
  ],
};

const stop = (stationId: string, arrival: number, departure = arrival) => ({
  stationId, track: null, arrival, departure,
});

describe('trainPolylines', () => {
  it('maps stops to points, dwell adds a horizontal segment', () => {
    const train: Train = {
      id: 't', number: '1', name: 'Os 1', typeId: null,
      path: [stop('A', 0), stop('B', 60, 120), stop('C', 200)],
    };
    expect(trainPolylines(route, train)).toEqual([[
      { t: 0, pos: 0 }, { t: 60, pos: 100 }, { t: 120, pos: 100 }, { t: 200, pos: 300 },
    ]]);
  });

  it('works in the opposite direction', () => {
    const train: Train = {
      id: 't', number: '2', name: 'Os 2', typeId: null,
      path: [stop('C', 0), stop('B', 50), stop('A', 90)],
    };
    const lines = trainPolylines(route, train);
    expect(lines).toHaveLength(1);
    expect(lines[0].map((p) => p.pos)).toEqual([300, 100, 0]);
  });

  it('breaks the line when the train leaves the route', () => {
    const train: Train = {
      id: 't', number: '3', name: 'Mn 3', typeId: null,
      path: [stop('A', 0), stop('B', 60), stop('X', 100), stop('C', 200), stop('B', 260)],
    };
    const lines = trainPolylines(route, train);
    expect(lines).toHaveLength(2);
    expect(lines[1][0]).toEqual({ t: 200, pos: 300 });
  });

  it('ignores trains with a single point on the route', () => {
    const train: Train = {
      id: 't', number: '4', name: 'Mn 4', typeId: null,
      path: [stop('X', 0), stop('A', 60), stop('Y', 100)],
    };
    expect(trainPolylines(route, train)).toEqual([]);
  });
});

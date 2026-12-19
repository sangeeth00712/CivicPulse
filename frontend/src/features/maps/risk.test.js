import { expect, it } from 'vitest';
import { riskData } from './risk.js';
import { drawHeat } from './drawHeat.js';

const m = { latitude: 18, longitude: 79, areaName: 'A', status: 'SUBMITTED', priorityLevel: 'HIGH' };

it('ranks active areas by total points with critical count as tie breaker', () => {
  const data = riskData([m, {...m, priorityLevel: 'LOW', status: 'REOPENED'},
    {...m, areaName: 'B', priorityLevel: 'CRITICAL'}]);
  expect(data.rows).toEqual([{ name: 'B', count: 1, critical: 1, score: 4 },
    { name: 'A', count: 2, critical: 0, score: 4 }]);
});

it('omits completed, rejected and unmappable reports', () => {
  expect(riskData([...[ 'CLOSED', 'RESOLVED', 'REJECTED' ].map(status => ({...m, status})),
    {...m, latitude: null}, {...m, longitude: 181}]).points.length).toBe(0);
});

it('only counts SLA demos when enabled', () => {
  const demo = [{...m, title: '[SLA-DEMO] Test'}];
  expect(riskData(demo).rows.length).toBe(0);
  expect(riskData(demo, true).rows.length).toBe(1);
});

it('adds overlapping reports and clears old heat on redraw', () => {
  let pixels;
  const ctx = { createImageData: () => ({data: new Uint8ClampedArray(4)}),
    putImageData: image => { pixels = [...image.data]; } };
  const canvas = { getContext: () => ctx };
  const map = { getSize: () => ({x: 1, y: 1}), latLngToContainerPoint: () => ({x: 0, y: 0}) };
  drawHeat(canvas, map, riskData([m, m]).points);
  expect(pixels).toEqual([220,38,38,215]);
  drawHeat(canvas, map, []);
  expect(pixels).toEqual([0,0,0,0]);
});

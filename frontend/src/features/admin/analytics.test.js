import { it, expect } from 'vitest';
import { summarize, percent } from './analytics.js';

const asOf = '2026-12-18T18:35:00Z';
const row = { reportedAt: asOf, department: 'Roads', status: 'SUBMITTED', priority: 'HIGH' };
const run = (rows, dept) => summarize({rows, asOf}, 7, dept);

it('uses IST midnight and includes empty dates', () => {
  const {trend, all} = run([row, {...row, reportedAt:'2026-12-12T18:29:59Z'}]);
  expect(trend.length).toBe(7);
  expect(trend.at(-1).date).toBe('2026-12-19');
  expect(trend[0].reports).toBe(0);
  expect(all.total).toBe(1);
});
it('filters departments and counts only active overdue work', () => {
  const late = {...row, deadline:'2026-12-18T17:00:00Z'};
  const result = run([late, {...late,status:'REJECTED'}, {...late,department:'Water'}], 'Roads');
  expect(result.all.active).toBe(1);
  expect(result.all.overdue).toBe(1);
  expect(result.priority.HIGH).toBe(2);
  expect(result.groups.length).toBe(1);
});
it('includes closure and ignores missing deadlines for compliance', () => {
  const done = {...row,status:'RESOLVED',resolvedAt:asOf};
  const {all} = run([{...done,deadline:asOf}, {...done,status:'CLOSED'}, {...done,deadline:'2026-12-18T15:00:00Z'}]);
  expect(all.done).toBe(3);
  expect(all.measured).toBe(2);
  expect(all.onTime).toBe(1);
});
it('distinguishes no data from zero percent', () => {
  expect(percent(0,0)).toBe('—');
  expect(percent(0,2)).toBe('0%');
  expect(percent(2,6)).toBe('33.3%');
});

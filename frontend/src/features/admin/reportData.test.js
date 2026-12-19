import { it, expect } from 'vitest';
import { summarize } from './analytics.js';
import { csv, reportTables } from './reportData.js';

const asOf = '2026-12-18T18:55:00Z';
const row = { department:'Public Works', reportedAt:asOf, priority:'MEDIUM', status:'SUBMITTED' };
const rows = [row, {...row, department:'Roads'}, {...row, status:'CLOSED', resolvedAt:asOf, deadline:asOf}];
const result = reportTables(summarize({rows, asOf}, 7, 'Public Works'), 'Public Works');

it('exports the selected department and its SLA denominator', () => {
  expect(result.summary.length).toBe(2);
  expect(result.summary[1].slice(2)).toEqual(['Public Works',2,1,0,0,1,'50%',1,1,'100%']);
});
it('includes zero days and uses the IST calendar boundary', () => {
  expect(result.daily.length).toBe(8);
  expect(result.daily[1]).toEqual(['2026-12-13','Public Works',0]);
  expect(result.daily.at(-1)).toEqual(['2026-12-19','Public Works',2]);
});
it('escapes quotes, commas and embedded line breaks', () => {
  expect(csv([['A, "B"\nC', 4]])).toBe('\uFEFF"A, ""B""\nC","4"\r\n');
});
it('quotes formula-like spreadsheet cells as text', () => {
  expect(csv([[' =1','+2','-3','@x']])).toBe("\uFEFF\"' =1\",\"'+2\",\"'-3\",\"'@x\"\r\n");
});

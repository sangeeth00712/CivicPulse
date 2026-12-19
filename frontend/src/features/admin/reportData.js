import { percent } from './analytics.js';

function cell(value) {
  const text = String(value);
  // Treat formula-like department names as literal spreadsheet text.
  const safe = /^[\s\x00-\x1f]*[=+@\-]/u.test(text) ? "'" + text : text;
  return '"' + safe.replaceAll('"', '""') + '"';
}

export function csv(rows) {
  return '\uFEFF' + rows.map(row => row.map(cell).join(',')).join('\r\n') + '\r\n';
}

export function reportTables({ all, groups, trend }, selected) {
  const start = trend[0].date;
  const end = trend.at(-1).date;
  const scope = selected || 'All departments';
  const metrics = (name, g) => [name, g.total, g.active, g.overdue, g.rejected, g.done,
    percent(g.done, g.total - g.rejected), g.onTime, g.measured, percent(g.onTime, g.measured)];
  const headings = ['Department','Total','Active','Overdue','Rejected','Resolved or closed',
    'Resolution rate','On time','Measured','On-time rate'];
  const departments = groups.map(([name, g]) => metrics(name, g));
  return {
    start, end, scope, departments, headings, total: metrics('Total', all),
    summary: [['From (IST)','Through (IST)', ...headings],
      ...departments.map(row => [start, end, ...row])],
    daily: [['Date (IST)','Department filter','Reports'], ...trend.map(t => [t.date, scope, t.reports])]
  };
}

export function downloadCsv(rows, name) {
  const url = URL.createObjectURL(new Blob([csv(rows)], { type: 'text/csv;charset=utf-8' }));
  const link = document.createElement('a');
  link.href = url;
  link.download = name;
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(url), 30000);
}

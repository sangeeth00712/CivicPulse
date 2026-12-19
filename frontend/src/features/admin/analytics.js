const DAY = 86400000;
// Calendar days in India, including the current partial day.
const dayKey = ms => new Date(ms + 330 * 60000).toISOString().slice(0, 10);

export function percent(n, d) {
  return d ? Number((100 * n / d).toFixed(1)) + '%' : '—';
}

function counts() {
  return { total: 0, active: 0, done: 0, rejected: 0, overdue: 0, measured: 0, onTime: 0 };
}

export function summarize({ rows, asOf }, days, department) {
  const now = Date.parse(asOf);
  const trend = new Map();
  for (let i = days - 1; i >= 0; i--) trend.set(dayKey(now - i * DAY), 0);
  const all = counts();
  const groups = new Map();
  const priority = { CRITICAL: 0, HIGH: 0, MEDIUM: 0, LOW: 0 };
  for (const row of rows) {
    if (department && row.department !== department) continue;
    const date = dayKey(Date.parse(row.reportedAt));
    if (!trend.has(date)) continue;
    trend.set(date, trend.get(date) + 1);
    priority[row.priority]++;
    if (!groups.has(row.department)) groups.set(row.department, counts());
    const due = Date.parse(row.deadline);
    const finished = Date.parse(row.resolvedAt);
    for (const g of [all, groups.get(row.department)]) {
      g.total++;
      if (row.status === 'REJECTED') g.rejected++;
      else if (['RESOLVED', 'CLOSED'].includes(row.status)) {
        g.done++;
        if (Number.isFinite(due) && Number.isFinite(finished)) {
          g.measured++;
          if (finished <= due) g.onTime++;
        }
      } else {
        g.active++;
        if (due < now) g.overdue++;
      }
    }
  }
  return { all, priority, trend: Array.from(trend, ([date, reports]) => ({date, reports})),
    groups: [...groups].sort((a,b) => b[1].active - a[1].active || a[0].localeCompare(b[0])) };
}

const weights = { LOW: 1, MEDIUM: 2, HIGH: 3, CRITICAL: 4 };
const active = new Set(['SUBMITTED', 'VERIFIED', 'ASSIGNED', 'IN_PROGRESS', 'REOPENED']);

export function riskData(markers, includeDemo = false) {
  const points = [];
  const areas = new Map();
  for (const m of markers) {
    if (!active.has(m.status) || (!includeDemo && m.title?.trim().startsWith('[SLA-DEMO]'))) continue;
    const lat = Number(m.latitude), lng = Number(m.longitude);
    const weight = weights[m.priorityLevel];
    if (!weight || !String(m.latitude ?? '').trim() || !String(m.longitude ?? '').trim()
        || !(Math.abs(lat) <= 90 && Math.abs(lng) <= 180)) continue;
    points.push({ lat, lng, weight });
    const name = m.areaName?.trim() || 'Unknown area';
    const row = areas.get(name) || { name, count: 0, score: 0, critical: 0 };
    row.count++;
    row.score += weight;
    if (weight === 4) row.critical++;
    areas.set(name, row);
  }
  const rows = [...areas.values()].sort((a, b) =>
    b.score - a.score || b.critical - a.critical || a.name.localeCompare(b.name));
  return { points, rows };
}

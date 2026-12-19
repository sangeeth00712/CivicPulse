import { useMemo, useState } from 'react';
import IssueMap from './IssueMap';
import { riskData } from './risk';

const center = [18.0072, 79.5584];

export default function AdminMap({ markers, onSelectMarker }) {
  const [heat, setHeat] = useState(false);
  const [demo, setDemo] = useState(false);
  const { points, rows } = useMemo(() => riskData(markers, demo), [markers, demo]);
  return (
    <div className="space-y-3">
      <div className="flex flex-wrap gap-3 items-center">
        {['Markers', 'Heatmap'].map((label, i) => (
          <button type="button" key={label} aria-pressed={heat === Boolean(i)}
            onClick={() => setHeat(Boolean(i))}
            className={`rounded-lg px-4 py-2 text-sm font-medium ${heat === Boolean(i) ? 'bg-navy text-white' : 'border border-slate-300 text-navy'}`}>
            {label}
          </button>
        ))}
        {heat && <label className="text-sm flex gap-2 items-center">
          <input type="checkbox" checked={demo} onChange={e => setDemo(e.target.checked)} />
          Include SLA demo reports
        </label>}
      </div>
      {heat && <div className="text-sm space-y-2">
        <p role="status" className="font-semibold text-navy">
          {points.length ? `${points.length} active reports with coordinates across ${rows.length} areas` : 'No active reports with coordinates match these filters.'}
        </p>
        <p className="text-muted">Each active report adds points by priority. Nearby reports overlap as you zoom. Red marks the highest local concentration. Resolved, closed and rejected reports are excluded.</p>
        <div className="flex flex-wrap gap-4">
          {['Low · 1', 'Medium · 2', 'High · 3', 'Critical · 4'].map((label, i) =>
            <span key={label} className="inline-flex gap-2 items-center">
              <span className="w-3 h-3 rounded-full" style={{backgroundColor: ['#16a34a','#facc15','#f97316','#dc2626'][i]}} />
              {label}
            </span>)}
        </div>
      </div>}
      <IssueMap center={center} zoom={12} heightClass="h-80" markers={heat ? [] : markers}
        heatPoints={heat ? points : null} onSelectMarker={onSelectMarker} />
      {heat && rows.length > 0 && <div className="overflow-x-auto">
        <table className="w-full text-sm text-left">
          <caption className="text-left font-semibold py-2 text-navy">Area ranking by total priority points · All matching areas, including those outside the map view</caption>
          <thead className="text-muted"><tr><th>Area</th><th>Active</th><th>Critical</th><th>Points</th></tr></thead>
          <tbody>{rows.map(row => <tr key={row.name} className="border-t border-slate-200">
            <th scope="row" className="py-2 font-medium">{row.name}</th>
            <td>{row.count}</td><td>{row.critical}</td><td className="font-semibold">{row.score}</td>
          </tr>)}</tbody>
        </table>
      </div>}
    </div>
  );
}

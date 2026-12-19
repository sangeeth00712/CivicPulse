import ReportExports from './ReportExports';
import { useEffect, useState } from 'react';
import api from '../../services/api';
import { summarize, percent } from './analytics.js';

const card = 'rounded-xl border border-slate-200 bg-white p-5 shadow-sm';
const colors = { CRITICAL: '#dc2626', HIGH: '#ea580c', MEDIUM: '#ca8a04', LOW: '#059669' };
const rate = g => percent(g.done, g.total - g.rejected);
const dayLabel = date => new Date(date).toLocaleDateString('en-IN', {
  day: 'numeric', month: 'short', timeZone: 'Asia/Kolkata'
});

export default function Analytics() {
  const [days, setDays] = useState(30);
  const [department, setDepartment] = useState('');
  const [data, setData] = useState(null);
  const [error, setError] = useState(false);
  const [request, setRequest] = useState(0);
  useEffect(() => {
    const controller = new AbortController();
    api.get('/api/admin/analytics', { signal: controller.signal })
      .then(({ data }) => { if (!controller.signal.aborted) setData(data); })
      .catch(() => { if (!controller.signal.aborted) setError(true); });
    return () => controller.abort();
  }, [request]);
  function refresh() {
    setData(null);
    setError(false);
    setRequest(n => n + 1);
  }
  if (error) return <div role="alert" className={card}>Could not load analytics. <button onClick={refresh} className="underline">Retry</button></div>;
  if (!data) return <p role="status">Loading analytics…</p>;
  const options = [...new Set(data.rows.map(r => r.department))].sort();
  const selected = options.includes(department) ? department : '';
  const summary = summarize(data, days, selected);
  const { all, trend, groups, priority } = summary;
  const peak = Math.max(1, ...trend.map(t => t.reports));
  return <section className={card + ' space-y-6'}>
    <div className="flex flex-wrap items-center gap-3">
      <div className="mr-auto">
        <h2 className="text-lg font-semibold">Complaint analytics</h2>
        <p className="text-sm text-slate-500">Reported in the selected period, including today (IST). Synthetic and SLA demo reports excluded.</p>
      </div>
      <select className="rounded-lg border p-2" aria-label="Reporting period" value={days} onChange={e => setDays(Number(e.target.value))}>
        {[7,30,90].map(n => <option key={n} value={n}>Last {n} days</option>)}
      </select>
      <select className="max-w-full rounded-lg border p-2" aria-label="Department" value={selected} onChange={e => setDepartment(e.target.value)}>
        <option value="">All departments</option>
        {options.map(name => <option key={name}>{name}</option>)}
      </select>
      <button className="font-medium text-teal-700" onClick={refresh}>Refresh</button>
    </div>
    {!all.total ? <p>No reports match these filters.</p> : <>
      <ReportExports summary={summary} selected={selected} asOf={data.asOf} />
      <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
        {[
          ['Reports', all.total, all.rejected + ' rejected'],
          ['Active', all.active, all.overdue + ' overdue'],
          ['Resolution rate', rate(all), all.done + ' resolved or closed'],
          ['On-time resolution', percent(all.onTime, all.measured), all.onTime + ' of ' + all.measured + ' measured']
        ].map(([label,value,note]) => <div key={label} className="rounded-lg bg-slate-50 p-4">
          <p className="text-sm text-slate-600">{label}</p>
          <p className="my-1 text-2xl font-semibold text-teal-700">{value}</p>
          <p className="text-xs text-slate-600">{note}</p>
        </div>)}
      </div>
      <div className="grid gap-8 md:grid-cols-2">
        <div>
          <h3 className="font-semibold">Reports by day</h3>
          <div className="mt-4 flex h-32 items-end gap-px border-b">
            {trend.map(t => <div key={t.date} className="group relative flex h-full flex-1 items-end" tabIndex={0}
              aria-label={t.date + ', ' + t.reports + ' reports'} role="img">
              <div className="w-full rounded-t bg-teal-600" style={{height: (100 * t.reports / peak) + '%'}} />
              <span className="absolute bottom-full right-0 z-10 hidden whitespace-nowrap rounded bg-slate-900 px-2 py-1 text-xs text-white group-hover:block group-focus:block">
                {dayLabel(t.date)} · {t.reports}
              </span>
            </div>)}
          </div>
          <div className="mt-2 flex justify-between text-xs text-slate-600">
            <span>{dayLabel(trend[0].date)}</span><span>Peak {peak}</span><span>{dayLabel(trend.at(-1).date)}</span>
          </div>
        </div>
        <div>
          <h3 className="font-semibold">Reports by priority</h3>
          {Object.entries(priority).map(([name,n]) => <div key={name} className="mt-4 flex items-center gap-3 text-sm">
            <span className="w-20 capitalize">{name.toLowerCase()}</span>
            <div className="flex-1 rounded bg-slate-100"><div className="h-2 rounded" style={{width: (100*n/all.total)+'%', background: colors[name]}} /></div>
            <strong>{n}</strong>
          </div>)}
        </div>
      </div>
      <div className="overflow-x-auto">
        <table className="w-full whitespace-nowrap text-right text-sm">
          <caption className="pb-3 text-left text-base font-semibold">Department performance</caption>
          <thead><tr>{['Department','Total','Active','Overdue','Rejected','Resolved / closed','Resolution rate','On time'].map(label =>
            <th key={label} className="p-2 text-slate-600 first:text-left">{label}</th>)}</tr></thead>
          <tbody>{groups.map(([name,g]) => <tr key={name} className="border-t">
            <th scope="row" className="p-2 text-left font-medium">{name}</th>
            {[g.total,g.active,g.overdue,g.rejected,g.done,rate(g),percent(g.onTime,g.measured)].map((v,i) => <td key={i} className="p-2">{v}</td>)}
          </tr>)}</tbody>
        </table>
      </div>
      <p className="text-sm text-slate-600">Resolution rate excludes rejected reports. On-time resolution counts completed reports with both a deadline and a resolution time. A dash means no eligible reports.</p>
    </>}
    <p className="text-xs text-slate-500">Updated {new Date(data.asOf).toLocaleString('en-IN', {timeZone:'Asia/Kolkata'})} IST</p>
  </section>;
}

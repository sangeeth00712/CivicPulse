import { createPortal } from 'react-dom';
import { Download, Printer } from 'lucide-react';
import { downloadCsv, reportTables } from './reportData.js';
import './reportPrint.css';

const action = 'inline-flex items-center gap-2 rounded-lg border border-slate-300 px-3 py-2 text-sm font-medium hover:bg-slate-50';
export default function ReportExports({ summary, selected, asOf }) {
  const t = reportTables(summary, selected);
  const name = (selected || 'all').replace(/[^a-zA-Z0-9]+/g, '-').toLowerCase();
  const file = type => 'CivicPulse-' + type + '-' + name + '-' + t.start + '-to-' + t.end + '.csv';
  const peak = Math.max(...summary.trend.map(day => day.reports));
  const peakDate = summary.trend.find(day => day.reports === peak).date;
  return <>
    <div className="flex flex-wrap items-center gap-2 border-t pt-4">
      <p className="mr-auto text-sm text-slate-600">Export filtered results · {t.start} to {t.end} IST</p>
      <button type="button" className={action} onClick={() => downloadCsv(t.summary, file('departments'))}>
        <Download size={16} /> Department CSV
      </button>
      <button type="button" className={action} onClick={() => downloadCsv(t.daily, file('daily'))}>
        <Download size={16} /> Daily CSV
      </button>
      <button type="button" className={action} onClick={() => window.print()}>
        <Printer size={16} /> Print / Save PDF
      </button>
    </div>
    {createPortal(<article className="cp-print">
      <header>CivicPulse · Administrator report</header>
      <h1>Complaint performance</h1>
      <p>{t.scope} · {t.start} through {t.end} IST</p>
      <p>Snapshot taken {new Date(asOf).toLocaleString('en-IN', {timeZone:'Asia/Kolkata'})} IST</p>
      <div className="cp-summary">
        {Object.entries(summary.priority).map(([level, count]) =>
          <div key={level}>{level}<strong>{count}</strong></div>)}
      </div>
      <p>Daily peak of {peak} reports, first reached on {peakDate}.</p>
      <h2>Department performance</h2>
      <table>
        <thead><tr>{t.headings.map(h => <th key={h}>{h}</th>)}</tr></thead>
        <tbody>{[...t.departments, t.total].map((row, index) =>
          <tr key={index}>{row.map((value,i) => <td key={i}>{value}</td>)}</tr>)}</tbody>
      </table>
      <footer>
        <p>Includes reports submitted during the selected period through the snapshot time. Synthetic and SLA demo reports are excluded.</p>
        <p>Resolution rate excludes rejected reports. On-time rate covers completed reports with a deadline and resolution time. A dash indicates no eligible reports.</p>
      </footer>
    </article>, document.body)}
  </>;
}

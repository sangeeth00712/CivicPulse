import { useEffect, useState } from 'react';
import api from '../../services/api';
import { PriorityBadge } from '../../components/StatusBadge';

export default function EscalationQueue({ onOpen, currentIssue }) {
  const [items, setItems] = useState(null);
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let active = true;
    let timer;
    async function refresh() {
      try {
        const { data } = await api.get('/api/admin/escalations');
        if (active) {
          setItems(data);
          setFailed(false);
        }
      } catch {
        if (active) setFailed(true);
      } finally {
        if (active) timer = setTimeout(refresh, 15000);
      }
    }
    refresh();
    return () => { active = false; clearTimeout(timer); };
  }, [currentIssue]);
  return (
    <section className="rounded-xl border border-slate-200 bg-white p-5 shadow-sm">
      <h2 className="font-semibold text-navy">Overdue complaints · All departments</h2>
      <p className="mt-1 text-sm text-slate-600" role="status">
        {failed ? 'Could not refresh escalations. Retrying shortly.' :
          items === null ? 'Checking deadlines…' :
          items.length ? `${items.length} awaiting review · Earliest deadline first` : 'No active escalations'}
      </p>
      {!failed && items?.length > 0 && (
        <div className="mt-3 max-h-60 divide-y overflow-auto">
          {items.map(item => (
            <button key={item.id} type="button" onClick={() => onOpen(item.id)}
              className="flex w-full flex-wrap items-center gap-3 py-3 text-left text-sm hover:bg-slate-50">
              <PriorityBadge priority={item.priority} />
              <span className="font-medium text-teal-700">{item.trackingId}</span>
              <span className="flex-1">{item.title}</span>
              <span className="text-slate-600">{item.department}</span>
              <span className="font-semibold text-red-700">Review</span>
            </button>
          ))}
        </div>
      )}
    </section>
  );
}

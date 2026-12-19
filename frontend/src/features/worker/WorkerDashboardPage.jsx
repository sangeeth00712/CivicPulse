import { useCallback, useEffect, useState } from 'react';
import DashboardLayout from '../../layouts/DashboardLayout';
import { workflowApi, getApiErrorMessage } from '../../services/api';
import IssueDetailModal from '../../components/IssueDetailModal';
import { StatusBadge, PriorityBadge } from '../../components/StatusBadge';

export default function WorkerDashboardPage() {
  const [tasks, setTasks] = useState([]);
  const [selected, setSelected] = useState(null);
  const [message, setMessage] = useState('Loading tasks…');
  const load = useCallback(async () => {
    try {
      const data = await workflowApi.tasks();
      setTasks(data);
      setMessage(data.length ? '' : 'No active assignments.');
    } catch (err) {
      setTasks([]);
      setMessage(getApiErrorMessage(err));
    }
  }, []);
  useEffect(() => { load(); }, [load]);
  return (
    <DashboardLayout title="Maintenance Worker Portal">
      <section className="bg-surface border rounded-xl shadow-sm p-6 space-y-4">
        <div className="flex justify-between items-center">
          <h2 className="text-lg font-semibold text-navy">My active repairs ({tasks.length})</h2>
          <button onClick={load} className="text-sm text-teal font-semibold">Refresh</button>
        </div>
        {message && <p role="status" className="text-sm text-muted">{message}</p>}
        {tasks.map(t => (
          <article key={t.id} className="border-t pt-4 flex flex-wrap items-center gap-3">
            <div className="flex-1 min-w-48">
              <p className="text-xs text-muted">{t.trackingId} · {t.areaName}</p>
              <h3 className="font-semibold text-navy">{t.title}</h3>
            </div>
            <PriorityBadge priority={t.priorityLevel} />
            <StatusBadge status={t.status} />
            <button className="bg-teal rounded-lg text-white text-sm px-4 py-2"
              onClick={() => setSelected(t.id)}>Open task</button>
          </article>
        ))}
      </section>
      <IssueDetailModal issueId={selected} onClose={() => setSelected(null)} onChanged={load} />
    </DashboardLayout>
  );
}

import { useCallback, useEffect, useRef, useState } from 'react';
import { Bell } from 'lucide-react';
import { notificationApi } from '../services/api';

export default function NotificationBell() {
  const [open, setOpen] = useState(false);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const generation = useRef(0);
  const root = useRef(null);
  const load = useCallback(async () => {
    const request = ++generation.current;
    try {
      const result = await notificationApi.inbox();
      if (request === generation.current) {
        setData(result);
        setError('');
      }
    } catch {
      if (request === generation.current) setError('Could not refresh notifications.');
    }
  }, []);

  useEffect(() => {
    load();
    const timer = setInterval(load, 30000);
    function outside(e) { if (!root.current?.contains(e.target)) setOpen(false); }
    document.addEventListener('pointerdown', outside);
    return () => {
      generation.current++;
      clearInterval(timer);
      document.removeEventListener('pointerdown', outside);
    };
  }, [load]);

  async function read(id) {
    setBusy(true);
    try {
      await notificationApi.read(id);
      await load();
    } catch {
      setError('Could not mark notification as read.');
    } finally { setBusy(false); }
  }

  return (
    <div ref={root} className="relative" onKeyDown={e => {
      if (e.key === 'Escape') { setOpen(false); root.current.querySelector('button').focus(); }
    }}>
      <button type="button" className="relative p-2 rounded-lg text-navy hover:bg-slate-100"
        aria-expanded={open} aria-label={`Notifications, ${data?.unread ?? 0} unread`}
        onClick={() => { if (!open) load(); setOpen(!open); }}>
        <Bell size={20} />
        {data?.unread > 0 && <span className="absolute -right-1 -top-1 text-xs rounded-full bg-red-600 text-white px-1.5">{data.unread}</span>}
      </button>
      {open && <section aria-label="Notifications" className="fixed right-3 sm:right-6 top-16 z-50 rounded-xl bg-white border border-slate-200 shadow-xl text-navy overflow-y-auto"
        style={{width:'min(390px, 94vw)', maxHeight:'70vh'}}>
        <div className="flex justify-between items-center p-4">
          <h2 className="font-semibold">Notifications</h2>
          <button type="button" className="text-sm text-teal" onClick={load}>Refresh</button>
        </div>
        {error && <p role="alert" className="px-4 pb-3 text-sm text-red-700">{error}</p>}
        {!error && !data && <p className="p-4">Loading…</p>}
        {data?.items.length === 0 && <p className="p-4 text-sm">No notifications yet.</p>}
        {data?.items.length > 0 && <p className="px-4 pb-3 text-xs text-muted">Up to 30 updates, unread first</p>}
        {data?.items.map(item => <article key={item.id} className={`border-t p-4 text-sm break-words ${item.read ? '' : 'bg-teal-light'}`}>
          <h3 className="font-semibold">{item.title}</h3>
          <p className="my-1">{item.message}</p>
          <div className="flex justify-between gap-2 text-xs">
            <time className="text-slate-600" dateTime={item.createdAt}>{new Date(item.createdAt).toLocaleString()}</time>
            {!item.read && <button type="button" className="font-semibold text-navy underline" disabled={busy}
              onClick={() => read(item.id)}>Mark as read</button>}
          </div>
        </article>)}
      </section>}
    </div>
  );
}

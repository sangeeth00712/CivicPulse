const STATUS_CLASSES = {
  SUBMITTED: 'bg-slate-100 text-slate-700',
  VERIFIED: 'bg-blue-100 text-blue-800',
  ASSIGNED: 'bg-indigo-100 text-indigo-800',
  IN_PROGRESS: 'bg-amber-100 text-amber-800',
  RESOLVED: 'bg-teal-light text-teal',
  CLOSED: 'bg-green-100 text-success',
  REJECTED: 'bg-red-100 text-critical',
  REOPENED: 'bg-orange-100 text-orange-800',
};

const PRIORITY_CLASSES = {
  CRITICAL: 'bg-red-100 text-critical',
  HIGH: 'bg-amber-100 text-amber-800',
  MEDIUM: 'bg-sky-100 text-sky-800',
  LOW: 'bg-slate-100 text-slate-700',
};

export function StatusBadge({ status }) {
  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${
        STATUS_CLASSES[status] || 'bg-slate-100 text-slate-700'
      }`}
    >
      {status}
    </span>
  );
}

export function PriorityBadge({ priority }) {
  return (
    <span
      className={`inline-flex items-center px-2 py-0.5 rounded-full text-xs font-medium ${
        PRIORITY_CLASSES[priority] || 'bg-slate-100 text-slate-700'
      }`}
    >
      {priority}
    </span>
  );
}

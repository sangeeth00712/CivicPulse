import { useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { workflowApi, getApiErrorMessage } from '../services/api';

const labels = {
  VERIFY: 'Verify report', REJECT: 'Reject report', ASSIGN: 'Assign worker',
  START: 'Accept and start work', RESOLVE: 'Submit repair', CLOSE: 'Confirm and close',
  REOPEN: 'Request another repair',
};

export function availableActions(role, issue) {
  if (issue.synthetic) return [];
  if (role === 'ADMIN') {
    if (issue.status === 'SUBMITTED') return ['VERIFY', 'REJECT'];
    if (['VERIFIED', 'REOPENED'].includes(issue.status)) return ['ASSIGN'];
  }
  if (role === 'WORKER') {
    if (issue.status === 'ASSIGNED') return ['START'];
    if (issue.status === 'IN_PROGRESS') return ['RESOLVE'];
  }
  if (issue.status === 'RESOLVED' &&
      (role === 'CITIZEN' || (role === 'ADMIN' && !issue.hasReporter))) return ['CLOSE', 'REOPEN'];
  return [];
}

export default function WorkflowActions({ issue, workers = [], onChanged }) {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [note, setNote] = useState('');
  const [worker, setWorker] = useState('');
  const [file, setFile] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const actions = availableActions(user.role, issue);
  const eligible = workers.filter(w => w.active && w.departmentId === issue.departmentId);

  async function submit(action) {
    setBusy(true);
    setError('');
    try {
      const updated = await workflowApi.change(issue, action, note.trim(), worker, file);
      showToast(updated.trackingId + ' · ' + updated.status.replaceAll('_', ' '), 'success');
      onChanged();
    } catch (err) {
      setError(getApiErrorMessage(err));
      setBusy(false);
    }
  }

  if (issue.synthetic) return <p className="text-sm text-muted">Sample report · read only</p>;
  return (
    <div className="text-sm space-y-3">
      {issue.assignedWorkerName && <p>Assigned to <strong>{issue.assignedWorkerName}</strong></p>}
      {actions.length > 0 && (
        <fieldset disabled={busy} className="rounded-xl border border-teal/30 bg-teal/5 p-4 space-y-3">
          {actions.includes('ASSIGN') && (
            <label className="block font-medium">{issue.departmentName} worker
              <select className="block w-full rounded-lg p-2 mt-1 border" value={worker}
                onChange={e => setWorker(e.target.value)}>
                <option value="">Select an active worker</option>
                {eligible.map(w => <option key={w.id} value={w.id}>{w.fullName} (#{w.id})</option>)}
              </select>
              {!eligible.length && <span>Add an active worker under Maintenance Workers first.</span>}
            </label>
          )}
          {actions.includes('RESOLVE') && (
            <label className="block font-medium">Completion photo (required)
              <input type="file" className="block mt-2 max-w-full" accept="image/jpeg,image/png,image/webp"
                onChange={e => setFile(e.target.files[0])} />
            </label>
          )}
          <label className="block font-medium">Timeline note
            <textarea maxLength={500} value={note} onChange={e => setNote(e.target.value)}
              className="mt-1 block w-full p-2 border rounded-lg font-normal" rows={2}
              placeholder={actions.includes('RESOLVE') ? 'Describe the repair (required)' :
                actions.includes('REJECT') ? 'Reason required for rejection' :
                actions.includes('REOPEN') ? 'Reason required to reopen' : 'Optional update'} />
          </label>
          {error && <p role="alert" className="text-red-700">{error}</p>}
          <div className="flex flex-wrap gap-2">
            {actions.map((action, index) => (
              <button key={action} type="button" onClick={() => submit(action)}
                disabled={busy || (action === 'ASSIGN' && !worker) || (action === 'RESOLVE' && !file)
                  || (['REJECT','REOPEN','RESOLVE'].includes(action) && !note.trim())}
                className={'rounded-lg px-4 py-2 font-medium disabled:opacity-50 ' +
                  (index ? 'bg-white border text-navy' : 'bg-teal text-white')}>
                {busy ? 'Saving…' : labels[action]}
              </button>
            ))}
          </div>
        </fieldset>
      )}
    </div>
  );
}

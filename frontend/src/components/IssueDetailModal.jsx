import WorkflowActions from "./WorkflowActions";
import { useEffect, useState } from 'react';
import { X, Clock, Image as ImageIcon, MapPin } from 'lucide-react';
import { issueApi, getApiErrorMessage } from '../services/api';
import { StatusBadge, PriorityBadge } from './StatusBadge';

export default function IssueDetailModal({ issueId, onClose, workers, onChanged }) {
  const [issue, setIssue] = useState(null);
  const [history, setHistory] = useState([]);
  const [images, setImages] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!issueId) return;
    let active = true;
    setLoading(true);
    setIssue(null);
    setError('');
    Promise.all([
      issueApi.getById(issueId),
      issueApi.getHistory(issueId),
      issueApi.listImages(issueId),
    ])
      .then(([issueData, historyData, imageData]) => {
        if (active) {
          setIssue(issueData);
          setHistory(historyData);
          setImages(imageData);
        }
      })
      .catch((err) => {
        if (active) {
          setError(getApiErrorMessage(err, 'Unable to load issue details.'));
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [issueId]);

  if (!issueId) return null;

  const baseUrl = import.meta.env.VITE_API_BASE_URL || '';

  return (
    <div
      className="fixed inset-0 z-50 bg-black/50 flex items-center justify-center p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="issue-detail-title"
    >
      <div className="bg-surface rounded-xl border border-slate-200 max-w-2xl w-full max-h-[90vh] overflow-y-auto shadow-xl">
        <div className="sticky top-0 bg-surface border-b border-slate-200 px-6 py-4 flex items-center justify-between">
          <div>
            <h2 id="issue-detail-title" className="text-lg font-semibold text-navy">
              {issue ? `${issue.trackingId} — ${issue.title}` : 'Issue Details'}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close issue details"
            className="p-1.5 rounded-lg text-muted hover:text-navy hover:bg-slate-100"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <div className="p-6 space-y-6">
          {loading ? (
            <p className="text-sm text-muted">Loading issue details...</p>
          ) : error ? (
            <p className="text-sm text-critical">{error}</p>
          ) : issue ? (
            <>
              <div className="flex flex-wrap items-center gap-2">
                <StatusBadge status={issue.status} />
                <PriorityBadge priority={issue.priorityLevel} />
                {issue.synthetic && (
                  <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-amber-100 text-amber-800">
                    SYNTHETIC DATA
                  </span>
                )}
                <span className="text-xs text-muted ml-auto">
                  Source: {issue.dataSourceName}
                </span>
              </div>

              <p className="text-sm text-navy leading-relaxed">{issue.description}</p>
              {issue.priorityScore != null && (
                <section className="rounded-lg border border-slate-200 bg-slate-50 p-4 text-sm">
                  <div className="flex justify-between font-semibold text-navy">
                    <span>{issue.priorityOverridden ? 'Priority (manual override)' : 'Priority at intake'}</span>
                    <span>{Number(issue.priorityScore).toFixed(2)} / 100</span>
                  </div>
                  <div className="mt-3 grid grid-cols-3 gap-3">
                    {[['Severity', issue.severityScore], ['Urgency', issue.urgencyScore], ['Impact', issue.impactScore]]
                      .map(([label, value]) => (
                        <div key={label}>
                          <div className="text-xs text-slate-600">{label} · {value}</div>
                          <div className="mt-1 h-1.5 overflow-hidden rounded-full bg-slate-200">
                            <div className="h-full bg-teal-600" style={{ width: `${value}%` }} />
                          </div>
                        </div>
                      ))}
                  </div>
                  <p className="mt-3 text-xs text-slate-600">Estimate based on category, report wording and age at intake. Review the evidence before acting.</p>
                </section>
              )}
              {issue.resolutionDeadline && (
                <div className="flex flex-wrap items-center gap-2 rounded-lg border border-slate-200 p-3 text-sm">
                  <Clock className="h-4 w-4" />
                  <span>Resolution deadline</span>
                  <time className="font-semibold" dateTime={issue.resolutionDeadline}>
                    {new Date(issue.resolutionDeadline).toLocaleString()}
                  </time>
                  {issue.title.startsWith('[SLA-DEMO]') && <span>Demo report</span>}
                </div>
              )}
              <WorkflowActions key={issue.id} issue={issue} workers={workers} onChanged={() => { onClose(); onChanged?.(); }} />

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs bg-slate-50 rounded-lg p-4 border border-slate-200">
                <div>
                  <span className="text-muted">Category:</span>{' '}
                  <span className="font-medium text-navy">{issue.categoryName}</span>
                </div>
                <div>
                  <span className="text-muted">Department:</span>{' '}
                  <span className="font-medium text-navy">{issue.departmentName}</span>
                </div>
                <div className="flex items-center gap-1">
                  <MapPin className="w-3.5 h-3.5 text-teal" />
                  <span className="text-muted">Area:</span>{' '}
                  <span className="font-medium text-navy">
                    {issue.areaName} ({issue.latitude}, {issue.longitude})
                  </span>
                </div>
                <div>
                  <span className="text-muted">Reported:</span>{' '}
                  <span className="font-medium text-navy">
                    {new Date(issue.reportedAt).toLocaleString()}
                  </span>
                </div>
              </div>

              <div>
                <h3 className="text-sm font-semibold text-navy flex items-center gap-1.5 mb-3">
                  <ImageIcon className="w-4 h-4 text-teal" />
                  Evidence Images ({images.length})
                </h3>
                {images.length === 0 ? (
                  <p className="text-xs text-muted">No evidence photographs uploaded yet.</p>
                ) : (
                  <div className="grid grid-cols-2 sm:grid-cols-3 gap-3">
                    {images.map((img) => (
                      <a
                        key={img.id}
                        href={`${baseUrl}${img.downloadUrl}`}
                        target="_blank"
                        rel="noreferrer"
                        className="block rounded-lg border border-slate-200 overflow-hidden bg-slate-50 hover:border-teal"
                      >
                        <img
                          src={`${baseUrl}${img.downloadUrl}`}
                          alt={`${img.imageStage} evidence`}
                          className="w-full h-28 object-cover"
                        />
                        <div className="px-2 py-1 text-[11px] text-muted flex justify-between">
                          <span>{img.imageStage}</span>
                          <span>{Math.round(img.fileSizeBytes / 1024)} KB</span>
                        </div>
                      </a>
                    ))}
                  </div>
                )}
              </div>

              <div>
                <h3 className="text-sm font-semibold text-navy flex items-center gap-1.5 mb-3">
                  <Clock className="w-4 h-4 text-teal" />
                  Status Timeline
                </h3>
                <ol className="space-y-3 border-l-2 border-slate-200 pl-4">
                  {history.map((h) => (
                    <li key={h.id} className="text-xs">
                      <div className="flex items-center gap-2">
                        <span className="font-semibold text-navy">{h.newStatus}</span>
                        {h.previousStatus && (
                          <span className="text-muted">from {h.previousStatus}</span>
                        )}
                        <span className="text-muted ml-auto">
                          {new Date(h.changedAt).toLocaleString()}
                        </span>
                      </div>
                      {h.remarks && <p className="text-muted mt-0.5">{h.remarks}</p>}
                    </li>
                  ))}
                </ol>
              </div>
            </>
          ) : null}
        </div>
      </div>
    </div>
  );
}

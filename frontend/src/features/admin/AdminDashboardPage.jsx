import { useCallback, useEffect, useRef, useState } from 'react';
import Analytics from './Analytics.jsx';
import EscalationQueue from './EscalationQueue';
import DashboardLayout from '../../layouts/DashboardLayout';
import {
  adminImportApi,
  adminWorkerApi,
  areaApi,
  categoryApi,
  departmentApi,
  getApiErrorMessage,
  issueApi,
} from '../../services/api';
import { useToast } from '../../context/ToastContext';
import AdminMap from '../maps/AdminMap';
import { StatusBadge, PriorityBadge } from '../../components/StatusBadge';
import IssueDetailModal from '../../components/IssueDetailModal';
import {
  BarChart3,
  UserPlus,
  Users,
  ShieldAlert,
  UploadCloud,
  Map as MapIcon,
  FileSpreadsheet,
  Eye,
} from 'lucide-react';

export default function AdminDashboardPage() {
  const { showToast } = useToast();
  const [activeTab, setActiveTab] = useState('issues');

  const [departments, setDepartments] = useState([]);
  const [categories, setCategories] = useState([]);
  const [areas, setAreas] = useState([]);
  const [workers, setWorkers] = useState([]);
  const [dataSources, setDataSources] = useState([]);
  const [importBatches, setImportBatches] = useState([]);

  const [issues, setIssues] = useState([]);
  const [mapMarkers, setMapMarkers] = useState([]);
  const [includeSynthetic, setIncludeSynthetic] = useState(false);
  const [filters, setFilters] = useState({ status: '', priorityLevel: '', categoryId: '', areaId: '', search: '' });
  const [selectedIssueId, setSelectedIssueId] = useState(null);

  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');

  // Worker creation state
  const [workerForm, setWorkerForm] = useState({
    fullName: '',
    email: '',
    phone: '',
    departmentId: '',
    password: '',
  });
  const [creatingWorker, setCreatingWorker] = useState(false);

  // CSV Import state
  const [csvFile, setCsvFile] = useState(null);
  const [dataSourceCode, setDataSourceCode] = useState('FIELD_SURVEY');
  const [previewData, setPreviewData] = useState(null);
  const [previewLoading, setPreviewLoading] = useState(false);
  const [importing, setImporting] = useState(false);

  const loadBaseData = useCallback(async () => {
    setLoading(true);
    setLoadError('');
    try {
      const [deptData, catData, areaData, workerData, sourceData, batchData] = await Promise.all([
        departmentApi.list(),
        categoryApi.list(),
        areaApi.list(),
        adminWorkerApi.list(),
        adminImportApi.listDataSources(),
        adminImportApi.listImports(),
      ]);
      setDepartments(deptData);
      setCategories(catData);
      setAreas(areaData);
      setWorkers(workerData);
      setDataSources(sourceData);
      setImportBatches(batchData);
      if (deptData.length > 0 && !workerForm.departmentId) {
        setWorkerForm((prev) => ({ ...prev, departmentId: String(deptData[0].id) }));
      }
    } catch (err) {
      setLoadError(getApiErrorMessage(err, 'Failed to load administrative data.'));
    } finally {
      setLoading(false);
    }
  }, [workerForm.departmentId]);

  const latestLoad = useRef(0);
  const loadIssuesAndMarkers = useCallback(async () => {
    const request = ++latestLoad.current;
    try {
      const query = {
        includeSynthetic,
        status: filters.status || undefined,
        priorityLevel: filters.priorityLevel || undefined,
        categoryId: filters.categoryId || undefined,
        areaId: filters.areaId || undefined,
        search: filters.search.trim() || undefined,
        size: 50,
      };
      const [issuePage, markersData] = await Promise.all([
        issueApi.listAll(query),
        issueApi.getMapMarkers({
          includeSynthetic,
          status: filters.status || undefined,
          priorityLevel: filters.priorityLevel || undefined,
          categoryId: filters.categoryId || undefined,
          areaId: filters.areaId || undefined,
        }),
      ]);
      if (request !== latestLoad.current) return;
      setIssues(issuePage.content || []);
      setMapMarkers(markersData);
    } catch (err) {
      if (request !== latestLoad.current) return;
      setMapMarkers([]);
      setIssues([]);
      showToast(getApiErrorMessage(err, 'Failed to load issues.'), 'error');
    }
  }, [includeSynthetic, filters, showToast]);

  useEffect(() => {
    loadBaseData();
  }, [loadBaseData]);

  useEffect(() => {
    loadIssuesAndMarkers();
  }, [loadIssuesAndMarkers]);

  const handleCreateWorker = async (e) => {
    e.preventDefault();
    setCreatingWorker(true);
    try {
      const created = await adminWorkerApi.create({
        fullName: workerForm.fullName.trim(),
        email: workerForm.email.trim(),
        phone: workerForm.phone.trim() || null,
        departmentId: Number(workerForm.departmentId),
        password: workerForm.password,
      });
      setWorkers((prev) => [...prev, created]);
      setWorkerForm((prev) => ({ ...prev, fullName: '', email: '', phone: '', password: '' }));
      showToast(`Created worker account for ${created.fullName}`, 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Could not create worker account.'), 'error');
    } finally {
      setCreatingWorker(false);
    }
  };

  const handleToggleWorker = async (worker) => {
    try {
      const updated = await adminWorkerApi.updateStatus(worker.id, !worker.active);
      setWorkers((prev) => prev.map((w) => (w.id === updated.id ? updated : w)));
      showToast(`${updated.fullName} is now ${updated.active ? 'active' : 'inactive'}.`, 'info');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Failed to update worker status.'), 'error');
    }
  };

  const handlePreviewCsv = async () => {
    if (!csvFile) {
      showToast('Select a CSV file first.', 'error');
      return;
    }
    setPreviewLoading(true);
    try {
      const preview = await adminImportApi.previewCsv(csvFile, dataSourceCode);
      setPreviewData(preview);
    } catch (err) {
      showToast(getApiErrorMessage(err, 'CSV preview failed.'), 'error');
    } finally {
      setPreviewLoading(false);
    }
  };

  const handleConfirmImport = async () => {
    if (!csvFile) return;
    setImporting(true);
    try {
      const batch = await adminImportApi.importCsv(csvFile, dataSourceCode);
      showToast(`Imported ${batch.insertedRows} records (${batch.dataSourceCode}).`, 'success');
      setPreviewData(null);
      setCsvFile(null);
      await Promise.all([loadBaseData(), loadIssuesAndMarkers()]);
    } catch (err) {
      showToast(getApiErrorMessage(err, 'CSV import failed.'), 'error');
    } finally {
      setImporting(false);
    }
  };

  const tabClass = (key) =>
    `px-4 py-2 rounded-lg text-sm font-medium transition-colors inline-flex items-center gap-2 ${
      activeTab === key
        ? 'bg-navy text-white'
        : 'bg-surface border border-slate-200 text-navy hover:bg-slate-50'
    }`;

  return (
    <DashboardLayout title="Administrator Command">
      <div className="space-y-6">
        <section className="grid grid-cols-1 sm:grid-cols-4 gap-4">
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">Loaded Issues</p>
            <p className="mt-2 text-2xl font-bold text-navy">{issues.length}</p>
          </div>
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">Departments</p>
            <p className="mt-2 text-2xl font-bold text-navy">{loading ? '...' : departments.length}</p>
          </div>
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">Active Workers</p>
            <p className="mt-2 text-2xl font-bold text-teal">
              {loading ? '...' : workers.filter((w) => w.active).length}
            </p>
          </div>
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">CSV Import Batches</p>
            <p className="mt-2 text-2xl font-bold text-navy">{loading ? '...' : importBatches.length}</p>
          </div>
        </section>

        {loadError && (
          <div role="alert" className="p-4 rounded-xl bg-red-50 border border-red-200 text-sm text-critical flex items-center gap-2">
            <ShieldAlert className="w-4 h-4 shrink-0" />
            <span>{loadError}</span>
          </div>
        )}

        <div className="flex flex-wrap items-center gap-2">
          <button type="button" onClick={() => setActiveTab('issues')} className={tabClass('issues')}>
            <MapIcon className="w-4 h-4" />
            Issues &amp; Geo Map
          </button>
          <button type="button" onClick={() => setActiveTab('analytics')} className={tabClass('analytics')}>
            <BarChart3 size={16} /> Analytics
          </button>
          <button type="button" onClick={() => setActiveTab('import')} className={tabClass('import')}>
            <FileSpreadsheet className="w-4 h-4" />
            CSV Import &amp; Sources
          </button>
          <button type="button" onClick={() => setActiveTab('workers')} className={tabClass('workers')}>
            <Users className="w-4 h-4" />
            Maintenance Workers
          </button>
        </div>

        {activeTab === 'analytics' && <Analytics />}
        {activeTab === 'issues' && (
          <div className="space-y-6">
            <EscalationQueue onOpen={setSelectedIssueId} currentIssue={selectedIssueId} />
            <section className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm space-y-4">
              <div className="flex flex-wrap items-center gap-3">
                <input
                  type="text"
                  value={filters.search}
                  onChange={(e) => setFilters((f) => ({ ...f, search: e.target.value }))}
                  placeholder="Search registry only..."
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm flex-1 min-w-[200px]"
                />
                <select
                  value={filters.categoryId}
                  onChange={(e) => setFilters((f) => ({ ...f, categoryId: e.target.value }))}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                >
                  <option value="">All Categories</option>
                  {categories.map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
                <select
                  value={filters.areaId}
                  onChange={(e) => setFilters((f) => ({ ...f, areaId: e.target.value }))}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                >
                  <option value="">All Areas</option>
                  {areas.map((a) => (
                    <option key={a.id} value={a.id}>{a.name}</option>
                  ))}
                </select>
                <select aria-label="Priority" value={filters.priorityLevel}
                  onChange={e => setFilters(f => ({ ...f, priorityLevel: e.target.value }))}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm">
                  <option value="">All Priorities</option>
                  {['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'].map(level =>
                    <option key={level} value={level}>{level}</option>)}
                </select>
                <select
                  value={filters.status}
                  onChange={(e) => setFilters((f) => ({ ...f, status: e.target.value }))}
                  className="rounded-lg border border-slate-300 px-3 py-1.5 text-sm"
                >
                  <option value="">All Statuses</option>
                  <option value="SUBMITTED">SUBMITTED</option>
                  <option value="VERIFIED">VERIFIED</option>
                  <option value="ASSIGNED">ASSIGNED</option>
                  <option value="IN_PROGRESS">IN_PROGRESS</option>
                  <option value="RESOLVED">RESOLVED</option>
                  <option value="CLOSED">CLOSED</option>
                  <option value="REOPENED">REOPENED</option>
                  <option value="REJECTED">REJECTED</option>
                </select>
                <label className="inline-flex items-center gap-2 text-xs font-medium text-navy cursor-pointer">
                  <input
                    type="checkbox"
                    checked={includeSynthetic}
                    onChange={(e) => setIncludeSynthetic(e.target.checked)}
                    className="rounded border-slate-300 text-teal focus:ring-teal"
                  />
                  Include SYNTHETIC demo records
                </label>
              </div>

              {includeSynthetic && (
                <div className="px-3 py-2 rounded-lg bg-amber-50 border border-amber-200 text-xs text-amber-900">
                  Demonstration Mode Active: Showing SYNTHETIC records alongside operational data.
                </div>
              )}

              <AdminMap markers={mapMarkers} onSelectMarker={setSelectedIssueId} />
            </section>

            <section className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
              <h2 className="text-lg font-semibold text-navy mb-4">Incident Registry ({issues.length})</h2>
              {issues.length === 0 ? (
                <p className="text-sm text-muted">No matching issues found. Toggle &ldquo;Include SYNTHETIC demo records&rdquo; or import a CSV dataset.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm text-left border-collapse">
                    <thead>
                      <tr className="border-b border-slate-200 text-xs uppercase text-muted">
                        <th className="py-2 pr-3">Tracking ID</th>
                        <th className="py-2 pr-3">Title &amp; Source</th>
                        <th className="py-2 pr-3">Area</th>
                        <th className="py-2 pr-3">Department</th>
                        <th className="py-2 pr-3">Priority</th>
                        <th className="py-2 pr-3">Status</th>
                        <th className="py-2 text-right">View</th>
                      </tr>
                    </thead>
                    <tbody>
                      {issues.map((issue) => (
                        <tr key={issue.id} className="border-b border-slate-100">
                          <td className="py-3 pr-3 font-mono text-xs font-semibold text-navy">{issue.trackingId}</td>
                          <td className="py-3 pr-3">
                            <div className="font-medium text-navy">{issue.title}</div>
                            <div className="text-xs text-muted flex items-center gap-2">
                              <span>{issue.categoryName}</span>
                              {issue.synthetic && (
                                <span className="px-1.5 py-0.2 rounded bg-amber-100 text-amber-800 text-[10px] font-semibold">
                                  SYNTHETIC
                                </span>
                              )}
                            </div>
                          </td>
                          <td className="py-3 pr-3 text-xs text-navy">{issue.areaName}</td>
                          <td className="py-3 pr-3 text-xs text-navy">{issue.departmentName}</td>
                          <td className="py-3 pr-3"><PriorityBadge priority={issue.priorityLevel} />
                            {issue.priorityScore != null && <span className="ml-2 text-xs text-slate-600">{Number(issue.priorityScore).toFixed(2)}/100</span>}</td>
                          <td className="py-3 pr-3"><StatusBadge status={issue.status} /></td>
                          <td className="py-3 text-right">
                            <button
                              type="button"
                              onClick={() => setSelectedIssueId(issue.id)}
                              className="inline-flex items-center gap-1 text-xs font-medium text-teal hover:underline"
                            >
                              <Eye className="w-3.5 h-3.5" />
                              Details
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </div>
        )}

        {activeTab === 'import' && (
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <section className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm space-y-4">
              <div className="flex items-center gap-2">
                <UploadCloud className="w-5 h-5 text-teal" />
                <h2 className="text-lg font-semibold text-navy">CSV Dataset Ingestion</h2>
              </div>
              <p className="text-xs text-muted">
                Required columns: <code>title, description, category, area, latitude, longitude, reported_at</code>.
              </p>

              <div>
                <label htmlFor="csv-source" className="block text-sm font-medium text-navy mb-1">
                  Data Source
                </label>
                <select
                  id="csv-source"
                  value={dataSourceCode}
                  onChange={(e) => setDataSourceCode(e.target.value)}
                  className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm"
                >
                  {dataSources
                    .filter((ds) => ds.code !== 'CITIZEN_PORTAL')
                    .map((ds) => (
                      <option key={ds.id} value={ds.code}>
                        {ds.name} {ds.synthetic ? '(SYNTHETIC)' : ''}
                      </option>
                    ))}
                </select>
              </div>

              <div>
                <label htmlFor="csv-file" className="block text-sm font-medium text-navy mb-1">
                  CSV File (max 5 MB)
                </label>
                <input
                  id="csv-file"
                  type="file"
                  accept=".csv,text/csv"
                  onChange={(e) => {
                    setCsvFile(e.target.files?.[0] || null);
                    setPreviewData(null);
                  }}
                  className="w-full text-sm text-muted file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:bg-teal-light file:text-teal file:font-medium"
                />
              </div>

              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={handlePreviewCsv}
                  disabled={previewLoading || !csvFile}
                  className="flex-1 py-2 rounded-lg border border-slate-300 bg-surface hover:bg-slate-50 text-navy text-sm font-medium disabled:opacity-50"
                >
                  {previewLoading ? 'Validating...' : 'Preview CSV'}
                </button>
                <button
                  type="button"
                  onClick={handleConfirmImport}
                  disabled={importing || !previewData || previewData.duplicateFileAlreadyImported || previewData.validRows === 0}
                  className="flex-1 py-2 rounded-lg bg-teal hover:bg-teal-hover text-white text-sm font-medium disabled:opacity-50"
                >
                  {importing ? 'Importing...' : 'Confirm Import'}
                </button>
              </div>

              {previewData && (
                <div className="p-4 rounded-lg bg-slate-50 border border-slate-200 text-xs space-y-2">
                  <div className="font-semibold text-navy">Preview: {previewData.fileName}</div>
                  {previewData.duplicateFileAlreadyImported && (
                    <p className="text-critical font-medium">
                      Duplicate file detected (identical SHA-256 already imported).
                    </p>
                  )}
                  <div className="grid grid-cols-3 gap-2">
                    <div>Total: <strong>{previewData.totalRows}</strong></div>
                    <div className="text-success">Valid: <strong>{previewData.validRows}</strong></div>
                    <div className="text-critical">Errors: <strong>{previewData.failedRows}</strong></div>
                  </div>
                  {previewData.rowErrors?.length > 0 && (
                    <ul className="list-disc pl-4 text-critical space-y-1 max-h-32 overflow-y-auto">
                      {previewData.rowErrors.map((err, idx) => (
                        <li key={idx}>Row {err.rowNumber}: {err.message}</li>
                      ))}
                    </ul>
                  )}
                </div>
              )}
            </section>

            <section className="lg:col-span-2 bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
              <h2 className="text-lg font-semibold text-navy mb-4">Import Batch History</h2>
              {importBatches.length === 0 ? (
                <p className="text-sm text-muted">No CSV batches imported yet.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm text-left border-collapse">
                    <thead>
                      <tr className="border-b border-slate-200 text-xs uppercase text-muted">
                        <th className="py-2 pr-3">File</th>
                        <th className="py-2 pr-3">Source</th>
                        <th className="py-2 pr-3">Inserted / Total</th>
                        <th className="py-2 pr-3">Status</th>
                        <th className="py-2">Imported At</th>
                      </tr>
                    </thead>
                    <tbody>
                      {importBatches.map((b) => (
                        <tr key={b.id} className="border-b border-slate-100">
                          <td className="py-3 pr-3 font-medium text-navy">{b.fileName}</td>
                          <td className="py-3 pr-3 text-xs">
                            {b.dataSourceName}
                            {b.synthetic && (
                              <span className="ml-1.5 px-1.5 py-0.5 rounded bg-amber-100 text-amber-800 text-[10px] font-semibold">
                                SYNTHETIC
                              </span>
                            )}
                          </td>
                          <td className="py-3 pr-3 text-xs">{b.insertedRows} / {b.totalRows}</td>
                          <td className="py-3 pr-3 text-xs font-medium text-teal">{b.status}</td>
                          <td className="py-3 text-xs text-muted">{new Date(b.createdAt).toLocaleString()}</td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </section>
          </div>
        )}

        {activeTab === 'workers' && (
          <section id="workers" className="grid grid-cols-1 lg:grid-cols-3 gap-6">
            <div className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
              <div className="flex items-center gap-2 mb-4">
                <UserPlus className="w-5 h-5 text-teal" />
                <h2 className="text-lg font-semibold text-navy">Create Worker Account</h2>
              </div>

              <form onSubmit={handleCreateWorker} className="space-y-3.5">
                <div>
                  <label htmlFor="w-name" className="block text-sm font-medium text-navy mb-1">Full Name</label>
                  <input
                    id="w-name"
                    type="text"
                    required
                    value={workerForm.fullName}
                    onChange={(e) => setWorkerForm((p) => ({ ...p, fullName: e.target.value }))}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  />
                </div>
                <div>
                  <label htmlFor="w-email" className="block text-sm font-medium text-navy mb-1">Email</label>
                  <input
                    id="w-email"
                    type="email"
                    required
                    value={workerForm.email}
                    onChange={(e) => setWorkerForm((p) => ({ ...p, email: e.target.value }))}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  />
                </div>
                <div>
                  <label htmlFor="w-phone" className="block text-sm font-medium text-navy mb-1">Phone (optional)</label>
                  <input
                    id="w-phone"
                    type="tel"
                    value={workerForm.phone}
                    onChange={(e) => setWorkerForm((p) => ({ ...p, phone: e.target.value }))}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  />
                </div>
                <div>
                  <label htmlFor="w-dept" className="block text-sm font-medium text-navy mb-1">Department</label>
                  <select
                    id="w-dept"
                    required
                    value={workerForm.departmentId}
                    onChange={(e) => setWorkerForm((p) => ({ ...p, departmentId: e.target.value }))}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  >
                    {departments.map((d) => (
                      <option key={d.id} value={d.id}>{d.name}</option>
                    ))}
                  </select>
                </div>
                <div>
                  <label htmlFor="w-pw" className="block text-sm font-medium text-navy mb-1">Initial Password</label>
                  <input
                    id="w-pw"
                    type="password"
                    required
                    minLength={8}
                    value={workerForm.password}
                    onChange={(e) => setWorkerForm((p) => ({ ...p, password: e.target.value }))}
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  />
                </div>
                <button
                  type="submit"
                  disabled={creatingWorker || departments.length === 0}
                  className="w-full py-2 rounded-lg bg-teal hover:bg-teal-hover disabled:opacity-60 text-white text-sm font-medium"
                >
                  {creatingWorker ? 'Provisioning...' : 'Provision Worker'}
                </button>
              </form>
            </div>

            <div className="lg:col-span-2 bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
              <div className="flex items-center gap-2 mb-4">
                <Users className="w-5 h-5 text-teal" />
                <h2 className="text-lg font-semibold text-navy">Maintenance Workforce</h2>
              </div>
              {workers.length === 0 ? (
                <p className="text-sm text-muted">No maintenance workers provisioned yet.</p>
              ) : (
                <div className="overflow-x-auto">
                  <table className="w-full text-sm text-left border-collapse">
                    <thead>
                      <tr className="border-b border-slate-200 text-xs uppercase text-muted">
                        <th className="py-2 pr-4">Name</th>
                        <th className="py-2 pr-4">Email</th>
                        <th className="py-2 pr-4">Department</th>
                        <th className="py-2 pr-4">Status</th>
                        <th className="py-2 text-right">Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {workers.map((w) => (
                        <tr key={w.id} className="border-b border-slate-100">
                          <td className="py-3 pr-4 font-medium text-navy">{w.fullName}</td>
                          <td className="py-3 pr-4 text-muted">{w.email}</td>
                          <td className="py-3 pr-4 text-navy">{w.departmentName || '—'}</td>
                          <td className="py-3 pr-4">
                            <span
                              className={`inline-flex px-2 py-0.5 rounded-full text-xs font-medium ${
                                w.active ? 'bg-green-100 text-success' : 'bg-slate-200 text-muted'
                              }`}
                            >
                              {w.active ? 'Active' : 'Inactive'}
                            </span>
                          </td>
                          <td className="py-3 text-right">
                            <button
                              type="button"
                              onClick={() => handleToggleWorker(w)}
                              className="text-xs font-medium text-teal hover:underline"
                            >
                              {w.active ? 'Deactivate' : 'Activate'}
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}
            </div>
          </section>
        )}
      </div>

      <IssueDetailModal workers={workers} onChanged={loadIssuesAndMarkers} issueId={selectedIssueId} onClose={() => setSelectedIssueId(null)} />
    </DashboardLayout>
  );
}

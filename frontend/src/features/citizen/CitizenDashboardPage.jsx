import NearbyCheck from './NearbyCheck';
import { useCallback, useEffect, useState } from 'react';
import DashboardLayout from '../../layouts/DashboardLayout';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { areaApi, categoryApi, getApiErrorMessage, issueApi } from '../../services/api';
import IssueMap from '../maps/IssueMap';
import { StatusBadge, PriorityBadge } from '../../components/StatusBadge';
import IssueDetailModal from '../../components/IssueDetailModal';
import { FilePlus2, Search, MapPin, Eye } from 'lucide-react';

export default function CitizenDashboardPage() {
  const { user } = useAuth();
  const { showToast } = useToast();

  const [categories, setCategories] = useState([]);
  const [areas, setAreas] = useState([]);
  const [issues, setIssues] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');

  const [showReportForm, setShowReportForm] = useState(false);
  const [selectedIssueId, setSelectedIssueId] = useState(null);

  const [form, setForm] = useState({
    title: '',
    description: '',
    categoryId: '',
    areaId: '',
    latitude: '18.0072000',
    longitude: '79.5584000',
  });
  const [evidenceFile, setEvidenceFile] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const loadMetadataAndIssues = useCallback(async () => {
    setLoading(true);
    try {
      const [catData, areaData, myIssuesPage] = await Promise.all([
        categoryApi.list(),
        areaApi.list(),
        issueApi.listMy({
          status: statusFilter || undefined,
          search: search.trim() || undefined,
          size: 50,
        }),
      ]);
      setCategories(catData);
      setAreas(areaData);
      setIssues(myIssuesPage.content || []);
      setForm((prev) => ({
        ...prev,
        categoryId: prev.categoryId || (catData[0] ? String(catData[0].id) : ''),
        areaId: prev.areaId || (areaData[0] ? String(areaData[0].id) : ''),
      }));
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Failed to load complaints.'), 'error');
    } finally {
      setLoading(false);
    }
  }, [search, statusFilter, showToast]);

  useEffect(() => {
    loadMetadataAndIssues();
  }, [loadMetadataAndIssues]);

  const handleAreaChange = (newAreaId) => {
    const selectedArea = areas.find((a) => String(a.id) === String(newAreaId));
    setForm((prev) => ({
      ...prev,
      areaId: newAreaId,
      latitude: selectedArea ? String(selectedArea.centerLat) : prev.latitude,
      longitude: selectedArea ? String(selectedArea.centerLng) : prev.longitude,
    }));
  };

  const handlePickLocation = (lat, lng) => {
    setForm((prev) => ({
      ...prev,
      latitude: String(lat),
      longitude: String(lng),
    }));
  };

  const selectedCategory = categories.find((c) => String(c.id) === String(form.categoryId));

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (form.title.trim().length < 5) {
      showToast('Title must be at least 5 characters.', 'error');
      return;
    }
    if (form.description.trim().length < 10) {
      showToast('Description must be at least 10 characters.', 'error');
      return;
    }
    setSubmitting(true);
    try {
      const created = await issueApi.create({
        title: form.title.trim(),
        description: form.description.trim(),
        categoryId: Number(form.categoryId),
        areaId: form.areaId ? Number(form.areaId) : null,
        latitude: Number(form.latitude),
        longitude: Number(form.longitude),
      });

      if (evidenceFile) {
        await issueApi.uploadImage(created.id, evidenceFile, 'REPORT');
      }

      showToast(`Complaint ${created.trackingId} submitted and routed to ${created.departmentName}.`, 'success');
      setShowReportForm(false);
      setEvidenceFile(null);
      setForm((prev) => ({ ...prev, title: '', description: '' }));
      await loadMetadataAndIssues();
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Failed to submit complaint.'), 'error');
    } finally {
      setSubmitting(false);
    }
  };

  const activeCount = issues.filter((i) => !['RESOLVED', 'CLOSED', 'REJECTED'].includes(i.status)).length;
  const resolvedCount = issues.filter((i) => ['RESOLVED', 'CLOSED'].includes(i.status)).length;

  return (
    <DashboardLayout title="Citizen Portal">
      <div className="space-y-6">
        <section className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h2 className="text-xl font-semibold text-navy">Welcome, {user?.fullName}</h2>
            <p className="text-sm text-muted mt-1">
              Report local infrastructure issues, pin map coordinates, upload evidence, and track status.
            </p>
          </div>
          <button
            type="button"
            onClick={() => setShowReportForm((v) => !v)}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-teal hover:bg-teal-hover text-white text-sm font-medium shrink-0"
          >
            <FilePlus2 className="w-4 h-4" />
            {showReportForm ? 'Close Report Form' : 'Report New Issue'}
          </button>
        </section>

        <section className="grid grid-cols-1 sm:grid-cols-3 gap-4">
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">Total Personal Complaints</p>
            <p className="mt-2 text-2xl font-bold text-navy">{loading ? '...' : issues.length}</p>
          </div>
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">Active Complaints</p>
            <p className="mt-2 text-2xl font-bold text-warning">{loading ? '...' : activeCount}</p>
          </div>
          <div className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
            <p className="text-xs font-medium text-muted uppercase">Resolved / Closed</p>
            <p className="mt-2 text-2xl font-bold text-success">{loading ? '...' : resolvedCount}</p>
          </div>
        </section>

        {showReportForm && (
          <section className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
            <h3 className="text-lg font-semibold text-navy mb-4">Submit Infrastructure Report</h3>
            <form onSubmit={handleSubmit} className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              <div className="space-y-4">
                <div>
                  <label htmlFor="issue-title" className="block text-sm font-medium text-navy mb-1">
                    Issue Title
                  </label>
                  <input
                    id="issue-title"
                    type="text"
                    required
                    value={form.title}
                    onChange={(e) => setForm((p) => ({ ...p, title: e.target.value }))}
                    placeholder="e.g., Deep pothole near bus shelter"
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label htmlFor="issue-cat" className="block text-sm font-medium text-navy mb-1">
                      Category
                    </label>
                    <select
                      id="issue-cat"
                      value={form.categoryId}
                      onChange={(e) => setForm((p) => ({ ...p, categoryId: e.target.value }))}
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                    >
                      {categories.map((c) => (
                        <option key={c.id} value={c.id}>
                          {c.name}
                        </option>
                      ))}
                    </select>
                    {selectedCategory && (
                      <p className="mt-1 text-[11px] text-teal">
                        Auto-routed to: {selectedCategory.defaultDepartmentName}
                      </p>
                    )}
                  </div>

                  <div>
                    <label htmlFor="issue-area" className="block text-sm font-medium text-navy mb-1">
                      Area
                    </label>
                    <select
                      id="issue-area"
                      value={form.areaId}
                      onChange={(e) => handleAreaChange(e.target.value)}
                      className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                    >
                      {areas.map((a) => (
                        <option key={a.id} value={a.id}>
                          {a.name} ({a.city})
                        </option>
                      ))}
                    </select>
                  </div>
                </div>

                <div>
                  <label htmlFor="issue-desc" className="block text-sm font-medium text-navy mb-1">
                    Description
                  </label>
                  <textarea
                    id="issue-desc"
                    rows={3}
                    required
                    value={form.description}
                    onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))}
                    placeholder="Describe the hazard, landmark, and impact..."
                    className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor="issue-evidence" className="block text-sm font-medium text-navy mb-1">
                    Evidence Photo (JPEG, PNG, or WebP, max 5 MB)
                  </label>
                  <input
                    id="issue-evidence"
                    type="file"
                    accept="image/jpeg,image/png,image/webp"
                    onChange={(e) => setEvidenceFile(e.target.files?.[0] || null)}
                    className="w-full text-sm text-muted file:mr-3 file:py-1.5 file:px-3 file:rounded-lg file:border-0 file:bg-teal-light file:text-teal file:font-medium"
                  />
                </div>

                <div className="grid grid-cols-2 gap-3">
                  <div>
                    <label htmlFor="issue-lat" className="block text-xs font-medium text-muted mb-1">
                      Latitude
                    </label>
                    <input
                      id="issue-lat"
                      type="number"
                      step="0.0000001"
                      value={form.latitude}
                      onChange={(e) => setForm((p) => ({ ...p, latitude: e.target.value }))}
                      className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-mono"
                    />
                  </div>
                  <div>
                    <label htmlFor="issue-lng" className="block text-xs font-medium text-muted mb-1">
                      Longitude
                    </label>
                    <input
                      id="issue-lng"
                      type="number"
                      step="0.0000001"
                      value={form.longitude}
                      onChange={(e) => setForm((p) => ({ ...p, longitude: e.target.value }))}
                      className="w-full rounded-lg border border-slate-300 px-3 py-1.5 text-sm font-mono"
                    />
                  </div>
                </div>

                <NearbyCheck key={[form.categoryId, form.latitude, form.longitude].join('|')}
                  categoryId={form.categoryId} latitude={form.latitude}
                  longitude={form.longitude} submitting={submitting} />
              </div>

              <div>
                <p className="text-sm font-medium text-navy mb-2 flex items-center gap-1.5">
                  <MapPin className="w-4 h-4 text-teal" />
                  Click on the map to set exact coordinates
                </p>
                <IssueMap
                  center={[Number(form.latitude) || 18.0072, Number(form.longitude) || 79.5584]}
                  selectedPosition={[Number(form.latitude), Number(form.longitude)]}
                  onPickLocation={handlePickLocation}
                  heightClass="h-80"
                />
              </div>
            </form>
          </section>
        )}

        <section className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          <div className="lg:col-span-2 bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-4">
              <h3 className="text-lg font-semibold text-navy">My Complaint History</h3>
              <div className="flex flex-wrap gap-2">
                <div className="relative">
                  <Search className="w-4 h-4 text-muted absolute left-2.5 top-2.5" />
                  <input
                    type="text"
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                    placeholder="Search ID or title..."
                    aria-label="Search my complaints"
                    className="pl-8 pr-3 py-1.5 rounded-lg border border-slate-300 text-sm focus:border-teal focus:outline-none"
                  />
                </div>
                <select
                  value={statusFilter}
                  onChange={(e) => setStatusFilter(e.target.value)}
                  aria-label="Filter by status"
                  className="rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm focus:border-teal focus:outline-none"
                >
                  <option value="">All Statuses</option>
                  <option value="SUBMITTED">SUBMITTED</option>
                  <option value="VERIFIED">VERIFIED</option>
                  <option value="ASSIGNED">ASSIGNED</option>
                  <option value="IN_PROGRESS">IN_PROGRESS</option>
                  <option value="RESOLVED">RESOLVED</option>
                  <option value="CLOSED">CLOSED</option>
                  <option value="REJECTED">REJECTED</option>
                  <option value="REOPENED">REOPENED</option>
                </select>
              </div>
            </div>

            {loading ? (
              <p className="text-sm text-muted">Loading your complaints...</p>
            ) : issues.length === 0 ? (
              <p className="text-sm text-muted">
                No complaints submitted yet. Click &ldquo;Report New Issue&rdquo; to submit your first report.
              </p>
            ) : (
              <div className="overflow-x-auto">
                <table className="w-full text-sm text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 text-xs uppercase text-muted">
                      <th className="py-2 pr-3">Tracking ID</th>
                      <th className="py-2 pr-3">Issue</th>
                      <th className="py-2 pr-3">Department</th>
                      <th className="py-2 pr-3">Priority</th>
                      <th className="py-2 pr-3">Status</th>
                      <th className="py-2 text-right">Details</th>
                    </tr>
                  </thead>
                  <tbody>
                    {issues.map((issue) => (
                      <tr key={issue.id} className="border-b border-slate-100">
                        <td className="py-3 pr-3 font-mono text-xs font-semibold text-navy">
                          {issue.trackingId}
                        </td>
                        <td className="py-3 pr-3">
                          <div className="font-medium text-navy">{issue.title}</div>
                          <div className="text-xs text-muted">
                            {issue.categoryName} • {issue.areaName}
                          </div>
                        </td>
                        <td className="py-3 pr-3 text-xs text-navy">{issue.departmentName}</td>
                        <td className="py-3 pr-3">
                          <PriorityBadge priority={issue.priorityLevel} />
                        </td>
                        <td className="py-3 pr-3">
                          <StatusBadge status={issue.status} />
                        </td>
                        <td className="py-3 text-right">
                          <button
                            type="button"
                            onClick={() => setSelectedIssueId(issue.id)}
                            className="inline-flex items-center gap-1 text-xs font-medium text-teal hover:underline"
                          >
                            <Eye className="w-3.5 h-3.5" />
                            View
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
            <h3 className="text-lg font-semibold text-navy mb-3">My Complaint Map</h3>
            <IssueMap
              markers={issues}
              center={[18.0072, 79.5584]}
              zoom={12}
              heightClass="h-80"
              onSelectMarker={(id) => setSelectedIssueId(id)}
            />
          </div>
        </section>
      </div>

      <IssueDetailModal onChanged={loadMetadataAndIssues} issueId={selectedIssueId} onClose={() => setSelectedIssueId(null)} />
    </DashboardLayout>
  );
}

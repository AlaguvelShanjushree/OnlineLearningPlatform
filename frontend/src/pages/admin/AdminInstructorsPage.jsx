import React, { useCallback, useEffect, useState } from 'react';
import { Plus, Edit2, UserX, Search } from 'lucide-react';
import { adminApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import Pagination from '../../components/Pagination';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { useToast } from '../../hooks/useToast';
import { extractApiError } from '../../utils/formatters';

export default function AdminInstructorsPage() {
  const { success, error } = useToast();
  const [rows, setRows] = useState([]);
  const [pageInfo, setPageInfo] = useState(null);
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', revenueSharePct: 70, status: 'ACTIVE' });
  const [saving, setSaving] = useState(false);
  const [confirmTarget, setConfirmTarget] = useState(null);

  const load = useCallback(() => {
    setLoading(true);
    adminApi.listInstructors({ page, size: 15, search: search.trim() || undefined, status: status || undefined })
      .then((res) => {
        setRows(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load instructors')))
      .finally(() => setLoading(false));
  }, [page, search, status, error]);

  useEffect(() => { load(); }, [load]);

  const openCreate = () => {
    setEditing(null);
    setForm({ firstName: '', lastName: '', email: '', revenueSharePct: 70, status: 'ACTIVE' });
    setModalOpen(true);
  };

  const openEdit = (row) => {
    setEditing(row);
    setForm({
      firstName: row.firstName,
      lastName: row.lastName,
      email: row.email,
      revenueSharePct: row.revenueSharePct,
      status: row.status
    });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = { ...form, revenueSharePct: Number(form.revenueSharePct) };
      if (editing) {
        await adminApi.updateInstructor(editing.id, payload);
        success('Instructor updated.');
      } else {
        await adminApi.createInstructor(payload);
        success('Instructor created.');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to save instructor'));
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivate = async () => {
    if (!confirmTarget) return;
    try {
      await adminApi.deactivateInstructor(confirmTarget.id);
      success('Instructor marked INACTIVE.');
      setConfirmTarget(null);
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to deactivate instructor'));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Instructor Management</h1>
          <p className="page-subtitle">Manage instructors and their revenue share percentages.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <Plus size={16} /> Add Instructor
        </button>
      </div>

      <div className="card filter-bar">
        <div style={{ position: 'relative', flex: '1 1 220px' }}>
          <Search size={16} style={{ position: 'absolute', left: 12, top: 13, color: 'var(--muted)' }} />
          <input
            type="text"
            className="form-control"
            style={{ paddingLeft: 36 }}
            placeholder="Search by name or email..."
            value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          />
        </div>
        <select className="form-control" style={{ width: 170 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All Statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="INACTIVE">INACTIVE</option>
        </select>
      </div>

      {loading ? <LoadingSpinner /> : rows.length === 0 ? <EmptyState title="No instructors found" /> : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Name</th>
                  <th>Email</th>
                  <th>Revenue Share %</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.id}>
                    <td>#{r.id}</td>
                    <td style={{ fontWeight: 600 }}>{r.fullName}</td>
                    <td>{r.email}</td>
                    <td><span className="badge badge-purple">{r.revenueSharePct}%</span></td>
                    <td><StatusBadge status={r.status} /></td>
                    <td>
                      <div style={{ display: 'flex', gap: 8 }}>
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(r)}>
                          <Edit2 size={14} /> Edit
                        </button>
                        {r.status === 'ACTIVE' && (
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => setConfirmTarget(r)}>
                            <UserX size={14} /> Deactivate
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination pageInfo={pageInfo} page={page} onPageChange={setPage} />
        </div>
      )}

      {modalOpen && (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>{editing ? 'Edit Instructor' : 'Add Instructor'}</h3>
            <form onSubmit={handleSave}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">First Name</label>
                  <input className="form-control" value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Last Name</label>
                  <input className="form-control" value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} required />
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Email</label>
                <input type="email" className="form-control" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Revenue Share (%)</label>
                  <input type="number" step="0.01" min="0" max="100" className="form-control" value={form.revenueSharePct} onChange={(e) => setForm({ ...form, revenueSharePct: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Status</label>
                  <select className="form-control" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                  </select>
                </div>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={Boolean(confirmTarget)}
        title="Deactivate Instructor"
        message={`Mark ${confirmTarget?.fullName} as INACTIVE?`}
        confirmText="Deactivate"
        onConfirm={handleDeactivate}
        onCancel={() => setConfirmTarget(null)}
      />
    </div>
  );
}

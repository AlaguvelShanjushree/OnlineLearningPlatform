import React, { useCallback, useEffect, useState } from 'react';
import { Plus, Edit2, Archive } from 'lucide-react';
import { adminApi, catalogApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import Pagination from '../../components/Pagination';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { useToast } from '../../hooks/useToast';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function AdminCoursesPage() {
  const { success, error } = useToast();
  const [rows, setRows] = useState([]);
  const [categories, setCategories] = useState([]);
  const [instructors, setInstructors] = useState([]);
  const [pageInfo, setPageInfo] = useState(null);
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [form, setForm] = useState({ instructorId: '', categoryId: '', title: '', description: '', price: 1500, status: 'DRAFT' });
  const [validationError, setValidationError] = useState('');
  const [saving, setSaving] = useState(false);
  const [confirmTarget, setConfirmTarget] = useState(null);

  const load = useCallback(() => {
    setLoading(true);
    catalogApi.listCourses({ page, size: 15, search: search.trim() || undefined, status: status || undefined })
      .then((res) => {
        setRows(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load courses')))
      .finally(() => setLoading(false));
  }, [page, search, status, error]);

  useEffect(() => {
    load();
    adminApi.listCategories({ size: 100 }).then((r) => setCategories(r.content || [])).catch(() => {});
    adminApi.listInstructors({ size: 100 }).then((r) => setInstructors(r.content || [])).catch(() => {});
  }, [load]);

  const openCreate = () => {
    setEditing(null);
    setValidationError('');
    setForm({
      instructorId: instructors[0]?.id || '',
      categoryId: categories[0]?.id || '',
      title: '',
      description: '',
      price: 1500,
      status: 'DRAFT'
    });
    setModalOpen(true);
  };

  const openEdit = (c) => {
    setEditing(c);
    setValidationError('');
    setForm({
      instructorId: c.instructorId,
      categoryId: c.categoryId,
      title: c.title,
      description: c.description || '',
      price: c.price,
      status: c.status
    });
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setValidationError('');
    const lessonCount = editing ? (editing.lessonCount ?? 0) : 0;
    if (form.status === 'ACTIVE' && lessonCount < 1) {
      const msg = 'Add at least one lesson before publishing this course.';
      setValidationError(msg);
      error(msg);
      return;
    }
    setSaving(true);
    try {
      const payload = {
        ...form,
        instructorId: Number(form.instructorId),
        categoryId: Number(form.categoryId),
        price: Number(form.price)
      };
      if (editing) {
        await catalogApi.updateCourse(editing.id, payload);
        success('Course updated.');
      } else {
        await catalogApi.createCourse(payload);
        success('Course created.');
      }
      setModalOpen(false);
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to save course'));
    } finally {
      setSaving(false);
    }
  };

  const handleDeactivate = async () => {
    if (!confirmTarget) return;
    try {
      await catalogApi.deactivateCourse(confirmTarget.id);
      success('Course set to INACTIVE.');
      setConfirmTarget(null);
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to deactivate course'));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Course Management</h1>
          <p className="page-subtitle">Oversee all courses across instructors and categories.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openCreate}>
          <Plus size={16} /> Add Course
        </button>
      </div>

      <div className="card filter-bar">
        <input
          type="text"
          className="form-control"
          style={{ flex: '1 1 240px' }}
          placeholder="Search courses..."
          value={search}
          onChange={(e) => { setSearch(e.target.value); setPage(0); }}
        />
        <select className="form-control" style={{ width: 170 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All Statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="DRAFT">DRAFT</option>
          <option value="INACTIVE">INACTIVE</option>
        </select>
      </div>

      {loading ? <LoadingSpinner /> : rows.length === 0 ? <EmptyState title="No courses found" /> : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Title</th>
                  <th>Instructor</th>
                  <th>Category</th>
                  <th>Price</th>
                  <th>Lessons</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((c) => (
                  <tr key={c.id}>
                    <td>#{c.id}</td>
                    <td style={{ fontWeight: 600 }}>{c.title}</td>
                    <td>{c.instructorName}</td>
                    <td>{c.categoryName}</td>
                    <td>{formatCurrency(c.price)}</td>
                    <td>{c.lessonCount}</td>
                    <td><StatusBadge status={c.status} /></td>
                    <td>
                      <div style={{ display: 'flex', gap: 8 }}>
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => openEdit(c)}>
                          <Edit2 size={14} /> Edit
                        </button>
                        {c.status !== 'INACTIVE' && (
                          <button type="button" className="btn btn-danger btn-sm" onClick={() => setConfirmTarget(c)}>
                            <Archive size={14} /> Deactivate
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
            <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>{editing ? 'Edit Course' : 'Add Course'}</h3>
            <form onSubmit={handleSave}>
              <div className="form-group">
                <label className="form-label">Course Title</label>
                <input className="form-control" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Instructor</label>
                  <select className="form-control" value={form.instructorId} onChange={(e) => setForm({ ...form, instructorId: e.target.value })} required>
                    <option value="">Select Instructor</option>
                    {instructors.map((i) => <option key={i.id} value={i.id}>{i.fullName}</option>)}
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Category</label>
                  <select className="form-control" value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} required>
                    <option value="">Select Category</option>
                    {categories.map((cat) => <option key={cat.id} value={cat.id}>{cat.name}</option>)}
                  </select>
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Description</label>
                <textarea className="form-control" rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Price (INR)</label>
                  <input type="number" step="0.01" min="0" className="form-control" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Status</label>
                  <select
                    className="form-control"
                    value={form.status}
                    onChange={(e) => {
                      setForm({ ...form, status: e.target.value });
                      if (e.target.value !== 'ACTIVE') setValidationError('');
                    }}
                  >
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="DRAFT">DRAFT</option>
                    <option value="INACTIVE">INACTIVE</option>
                  </select>
                </div>
              </div>
              {validationError && (
                <div style={{ color: 'var(--danger)', fontSize: '0.86rem', fontWeight: 600, marginBottom: 12 }}>
                  {validationError}
                </div>
              )}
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
        title="Deactivate Course"
        message={`Set "${confirmTarget?.title}" to INACTIVE?`}
        confirmText="Deactivate"
        onConfirm={handleDeactivate}
        onCancel={() => setConfirmTarget(null)}
      />
    </div>
  );
}

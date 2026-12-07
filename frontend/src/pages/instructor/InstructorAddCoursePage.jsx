import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { catalogApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import { extractApiError } from '../../utils/formatters';

export default function InstructorAddCoursePage() {
  const { user } = useAuth();
  const { success, error } = useToast();
  const navigate = useNavigate();

  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState({ categoryId: '', title: '', description: '', price: 1500, status: 'DRAFT' });
  const [validationError, setValidationError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    catalogApi.listPublicCategories()
      .then((list) => {
        setCategories(list || []);
        if (list?.length) setForm((f) => ({ ...f, categoryId: list[0].id }));
      })
      .catch(() => {});
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setValidationError('');
    if (form.status === 'ACTIVE') {
      const msg = 'Add at least one lesson before publishing this course.';
      setValidationError(msg);
      error(msg);
      return;
    }
    setSaving(true);
    try {
      await catalogApi.createCourse({
        instructorId: user.instructorId,
        categoryId: Number(form.categoryId),
        title: form.title.trim(),
        description: form.description,
        price: Number(form.price),
        status: form.status
      });
      success('Course created successfully!');
      navigate('/instructor/courses');
    } catch (err) {
      error(extractApiError(err, 'Failed to create course'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div style={{ maxWidth: 680 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Add New Course</h1>
          <p className="page-subtitle">Publish a new course under your instructor profile.</p>
        </div>
      </div>

      <div className="card">
        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">Course Title</label>
            <input className="form-control" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required />
          </div>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">Category</label>
              <select className="form-control" value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })} required>
                <option value="">Select Category</option>
                {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
              </select>
            </div>
            <div className="form-group">
              <label className="form-label">Price (INR)</label>
              <input type="number" step="0.01" min="0" className="form-control" value={form.price} onChange={(e) => setForm({ ...form, price: e.target.value })} required />
            </div>
          </div>
          <div className="form-group">
            <label className="form-label">Description</label>
            <textarea className="form-control" rows={4} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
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
              <option value="DRAFT">DRAFT</option>
              <option value="INACTIVE">INACTIVE</option>
              <option value="ACTIVE">ACTIVE</option>
            </select>
            <small style={{ color: 'var(--muted)', display: 'block', marginTop: 4 }}>
              Save as DRAFT first, add at least one lesson, then publish as ACTIVE.
            </small>
            {validationError && (
              <div style={{ color: 'var(--danger)', fontSize: '0.86rem', fontWeight: 600, marginTop: 6 }}>
                {validationError}
              </div>
            )}
          </div>
          <div style={{ display: 'flex', gap: 10 }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Creating...' : 'Create Course'}</button>
            <button type="button" className="btn btn-outline" onClick={() => navigate('/instructor/courses')}>Cancel</button>
          </div>
        </form>
      </div>
    </div>
  );
}

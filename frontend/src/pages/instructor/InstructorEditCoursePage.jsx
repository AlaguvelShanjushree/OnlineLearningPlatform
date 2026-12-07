import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { catalogApi } from '../../services/platformService';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import { extractApiError } from '../../utils/formatters';

export default function InstructorEditCoursePage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { success, error } = useToast();

  const [categories, setCategories] = useState([]);
  const [form, setForm] = useState(null);
  const [lessonCount, setLessonCount] = useState(0);
  const [validationError, setValidationError] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    Promise.all([catalogApi.getCourse(id), catalogApi.listPublicCategories()])
      .then(([course, cats]) => {
        setCategories(cats || []);
        setLessonCount(course.lessonCount ?? 0);
        setForm({
          instructorId: course.instructorId,
          categoryId: course.categoryId,
          title: course.title,
          description: course.description || '',
          price: course.price,
          status: course.status
        });
      })
      .catch((err) => error(extractApiError(err, 'Failed to load course')))
      .finally(() => setLoading(false));
  }, [id, error]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setValidationError('');
    if (form.status === 'ACTIVE' && lessonCount < 1) {
      const msg = 'Add at least one lesson before publishing this course.';
      setValidationError(msg);
      error(msg);
      return;
    }
    setSaving(true);
    try {
      await catalogApi.updateCourse(id, {
        ...form,
        categoryId: Number(form.categoryId),
        price: Number(form.price)
      });
      success('Course updated successfully.');
      navigate('/instructor/courses');
    } catch (err) {
      error(extractApiError(err, 'Failed to update course'));
    } finally {
      setSaving(false);
    }
  };

  if (loading || !form) return <LoadingSpinner />;

  return (
    <div style={{ maxWidth: 680 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Edit Course #{id}</h1>
          <p className="page-subtitle">Update pricing, category, description, or status.</p>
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
            <label className="form-label">Status ({lessonCount} lesson{lessonCount === 1 ? '' : 's'})</label>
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
            {lessonCount < 1 && (
              <div style={{ fontSize: '0.84rem', color: 'var(--muted)', marginTop: 6 }}>
                This course has 0 lessons. <Link to={`/instructor/lessons?courseId=${id}`} style={{ color: 'var(--primary)', fontWeight: 600 }}>Add a lesson</Link> before publishing as ACTIVE.
              </div>
            )}
            {validationError && (
              <div style={{ color: 'var(--danger)', fontSize: '0.86rem', fontWeight: 600, marginTop: 6 }}>
                {validationError}
              </div>
            )}
          </div>
          <div style={{ display: 'flex', gap: 10 }}>
            <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Changes'}</button>
            <button type="button" className="btn btn-outline" onClick={() => navigate('/instructor/courses')}>Cancel</button>
          </div>
        </form>
      </div>
    </div>
  );
}

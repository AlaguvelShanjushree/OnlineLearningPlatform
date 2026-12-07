import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { PlusCircle, Edit2, FileText } from 'lucide-react';
import { catalogApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function InstructorCoursesPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [courses, setCourses] = useState([]);
  const [loading, setLoading] = useState(true);

  const load = useCallback(() => {
    if (!user?.instructorId) { setLoading(false); return; }
    setLoading(true);
    catalogApi.listCourses({ instructorId: user.instructorId, size: 50 })
      .then((res) => setCourses(res.content || []))
      .catch((err) => error(extractApiError(err, 'Failed to load your courses')))
      .finally(() => setLoading(false));
  }, [user, error]);

  useEffect(() => { load(); }, [load]);

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Courses</h1>
          <p className="page-subtitle">Manage your published and draft courses.</p>
        </div>
        <Link to="/instructor/courses/new" className="btn btn-primary">
          <PlusCircle size={16} /> Add Course
        </Link>
      </div>

      {courses.length === 0 ? (
        <EmptyState
          title="No courses created yet"
          message="Create your first course and start adding lessons."
          action={<Link to="/instructor/courses/new" className="btn btn-primary btn-sm">Add Course</Link>}
        />
      ) : (
        <div className="grid-3">
          {courses.map((c) => (
            <div key={c.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <span className="badge badge-info">{c.categoryName}</span>
                <StatusBadge status={c.status} />
              </div>
              <h3 style={{ margin: 0, color: 'var(--navy)' }}>{c.title}</h3>
              <p style={{ margin: 0, color: 'var(--muted)', fontSize: '0.88rem', flex: 1 }}>
                {c.description || 'No description provided.'}
              </p>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontWeight: 700, fontSize: '0.92rem' }}>
                <span>{formatCurrency(c.price)}</span>
                <span style={{ color: 'var(--muted)', fontWeight: 500 }}>{c.lessonCount} lessons</span>
              </div>
              <div style={{ display: 'flex', gap: 8, marginTop: 6 }}>
                <Link to={`/instructor/courses/${c.id}/edit`} className="btn btn-outline btn-sm" style={{ flex: 1 }}>
                  <Edit2 size={14} /> Edit
                </Link>
                <Link to={`/instructor/lessons?courseId=${c.id}`} className="btn btn-primary btn-sm" style={{ flex: 1 }}>
                  <FileText size={14} /> Lessons
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

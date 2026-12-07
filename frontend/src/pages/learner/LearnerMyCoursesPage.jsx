import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { PlayCircle } from 'lucide-react';
import { learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import { extractApiError, formatCurrency, formatDate } from '../../utils/formatters';

export default function LearnerMyCoursesPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [enrolments, setEnrolments] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    learnerApi.myEnrolments(user.learnerId, { size: 50 })
      .then((res) => setEnrolments(res.content || []))
      .catch((err) => error(extractApiError(err, 'Failed to load enrolled courses')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Enrolled Courses</h1>
          <p className="page-subtitle">Continue learning your courses and track completion toward certificates.</p>
        </div>
        <Link to="/learner/browse" className="btn btn-primary btn-sm">Browse More</Link>
      </div>

      {enrolments.length === 0 ? (
        <EmptyState
          title="No enrolled courses"
          message="Browse our catalogue to enrol in your first course."
          action={<Link to="/learner/browse" className="btn btn-primary btn-sm">Browse Courses</Link>}
        />
      ) : (
        <div className="grid-3">
          {enrolments.map((e) => (
            <div key={e.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <StatusBadge status={e.status} />
                <StatusBadge status={e.paymentStatus} />
              </div>
              <h3 style={{ margin: 0, color: 'var(--navy)' }}>{e.courseTitle}</h3>
              <div style={{ fontSize: '0.84rem', color: 'var(--muted)' }}>
                Enrolled on {formatDate(e.enrolledAt)} • Amount {formatCurrency(e.finalAmount)}
                {e.paymentStatus === 'REFUNDED' && e.status === 'COMPLETED' && ' • Partial refund processed (completion retained)'}
                {e.status === 'CANCELLED' && ' • Enrolment cancelled after full refund'}
              </div>
              <div>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.84rem', marginBottom: 4 }}>
                  <span>Completion</span>
                  <strong>{e.completionPercentage ?? 0}%</strong>
                </div>
                <div className="progress-track">
                  <div className="progress-fill" style={{ width: `${e.completionPercentage ?? 0}%` }} />
                </div>
              </div>
              {e.status === 'CANCELLED' ? (
                <button type="button" className="btn btn-outline btn-sm" style={{ marginTop: 'auto' }} disabled>
                  Access Revoked (Refunded)
                </button>
              ) : (
                <Link to={`/learner/courses/${e.courseId}`} className="btn btn-primary btn-sm" style={{ marginTop: 'auto' }}>
                  <PlayCircle size={15} /> Open Course
                </Link>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import { extractApiError, formatDateTime } from '../../utils/formatters';

export default function LearnerProgressPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [summary, setSummary] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    learnerApi.getProgress(user.learnerId)
      .then(setSummary)
      .catch((err) => error(extractApiError(err, 'Failed to load learning progress')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner />;
  if (!summary) return null;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Learning Progress</h1>
          <p className="page-subtitle">Course completion percentages from <code>V_LEARNER_COURSE_COMPLETION</code> and lesson history.</p>
        </div>
      </div>

      <div className="card" style={{ marginBottom: 22 }}>
        <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Course-Level Completion</h3>
        {(summary.courseCompletions || []).length === 0 ? (
          <EmptyState title="No enrolled courses yet" />
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            {summary.courseCompletions.map((c) => (
              <div key={c.COURSE_ID}>
                <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 5 }}>
                  <Link to={`/learner/courses/${c.COURSE_ID}`} style={{ fontWeight: 700, color: 'var(--primary)' }}>
                    {c.COURSE_TITLE}
                  </Link>
                  <strong>{c.COMPLETION_PERCENTAGE}%</strong>
                </div>
                <div className="progress-track">
                  <div className="progress-fill" style={{ width: `${c.COMPLETION_PERCENTAGE || 0}%` }} />
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Lesson-by-Lesson Activity</h3>
        {(summary.lessonProgress || []).length === 0 ? (
          <p style={{ color: 'var(--muted)' }}>No lessons started yet.</p>
        ) : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Lesson</th>
                  <th>Course ID</th>
                  <th>Progress %</th>
                  <th>Status</th>
                  <th>Started</th>
                  <th>Completed</th>
                </tr>
              </thead>
              <tbody>
                {summary.lessonProgress.map((lp) => (
                  <tr key={lp.id}>
                    <td style={{ fontWeight: 600 }}>
                      <Link to={`/learner/courses/${lp.courseId}/lessons/${lp.lessonId}`} style={{ color: 'var(--primary)' }}>
                        {lp.lessonTitle || `Lesson #${lp.lessonId}`}
                      </Link>
                    </td>
                    <td>#{lp.courseId}</td>
                    <td>{lp.completionPct}%</td>
                    <td><StatusBadge status={lp.progressStatus} /></td>
                    <td>{formatDateTime(lp.startedAt)}</td>
                    <td>{formatDateTime(lp.completedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
}

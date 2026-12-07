import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, CheckCircle2, Clock, TrendingUp, Award, ArrowRight } from 'lucide-react';
import { learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import { extractApiError, formatDateTime } from '../../utils/formatters';

export default function LearnerDashboardPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    learnerApi.getDashboard(user.learnerId)
      .then(setData)
      .catch((err) => error(extractApiError(err, 'Failed to load learner dashboard')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner label="Loading your learning dashboard..." />;
  if (!data) return <div className="card">No learner profile linked to this account.</div>;

  const kpis = [
    { label: 'Enrolled Courses', value: data.totalEnrolledCourses, icon: BookOpen },
    { label: 'Completed Courses', value: data.completedCourses, icon: CheckCircle2 },
    { label: 'In Progress', value: data.inProgressCourses, icon: Clock },
    { label: 'Overall Progress', value: `${data.overallLearningProgress}%`, icon: TrendingUp },
    { label: 'Available Certificates', value: data.availableCertificates, icon: Award }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Learner Dashboard</h1>
          <p className="page-subtitle">Your live course progress, recent activities, and earned certificates.</p>
        </div>
        <Link to="/learner/browse" className="btn btn-primary">
          Browse New Courses <ArrowRight size={16} />
        </Link>
      </div>

      <div className="grid-3" style={{ marginBottom: 24 }}>
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className="kpi-card">
              <div>
                <div className="kpi-label">{k.label}</div>
                <div className="kpi-value" style={{ fontSize: '1.45rem' }}>{k.value}</div>
              </div>
              <div className="kpi-icon"><Icon size={20} /></div>
            </div>
          );
        })}
      </div>

      <div className="grid-2">
        <div className="card">
          <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Course Completion Progress</h3>
          {(data.courseCompletions || []).length === 0 ? (
            <p style={{ color: 'var(--muted)' }}>You have not enrolled in any courses yet.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
              {data.courseCompletions.map((c) => (
                <div key={c.COURSE_ID}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 5, fontSize: '0.9rem' }}>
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
          <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Recent Activities</h3>
          {(data.recentActivities || []).length === 0 ? (
            <p style={{ color: 'var(--muted)' }}>No recent activities recorded yet.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {data.recentActivities.map((act, idx) => (
                <div key={idx} style={{ padding: '10px 12px', borderRadius: 10, border: '1px solid var(--border)' }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
                    <strong style={{ fontSize: '0.9rem', color: 'var(--navy)' }}>{act.TITLE}</strong>
                    <span className="badge badge-info">{act.ACTIVITY_TYPE}</span>
                  </div>
                  <div style={{ fontSize: '0.8rem', color: 'var(--muted)', marginTop: 3 }}>
                    {act.COURSE_TITLE} • {formatDateTime(act.ACTIVITY_AT)}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

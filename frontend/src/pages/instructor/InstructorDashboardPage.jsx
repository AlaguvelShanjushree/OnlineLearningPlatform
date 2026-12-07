import React, { useEffect, useState } from 'react';
import { BookOpen, Users, Wallet, Clock, CheckCircle2 } from 'lucide-react';
import { instructorApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function InstructorDashboardPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.instructorId) { setLoading(false); return; }
    instructorApi.getDashboard(user.instructorId)
      .then(setData)
      .catch((err) => error(extractApiError(err, 'Failed to load instructor dashboard')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner label="Loading Instructor dashboard..." />;
  if (!data) return <div className="card">No instructor profile linked to this account.</div>;

  const kpis = [
    { label: 'My Courses', value: data.totalCourses, icon: BookOpen },
    { label: 'Enrolled Learners', value: data.totalEnrolledLearners, icon: Users },
    { label: 'Instructor Payout (Total)', value: formatCurrency(data.totalEarnings), icon: Wallet },
    { label: 'Pending Payout', value: `${data.pendingPayoutCount} (${formatCurrency(data.pendingPayoutAmount)})`, icon: Clock },
    { label: 'Paid Payout', value: `${data.paidPayoutCount} (${formatCurrency(data.paidPayoutAmount)})`, icon: CheckCircle2 }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Instructor Dashboard</h1>
          <p className="page-subtitle">Course-wise enrolment performance, completion rates, and payout summaries.</p>
        </div>
      </div>

      <div className="grid-3" style={{ marginBottom: 24 }}>
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className="kpi-card">
              <div>
                <div className="kpi-label">{k.label}</div>
                <div className="kpi-value" style={{ fontSize: '1.35rem' }}>{k.value}</div>
              </div>
              <div className="kpi-icon"><Icon size={20} /></div>
            </div>
          );
        })}
      </div>

      <div className="card">
        <h3 style={{ margin: '0 0 14px', color: 'var(--navy)' }}>Course-Wise Performance</h3>
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Course</th>
                <th>Price</th>
                <th>Status</th>
                <th>Enrolments</th>
                <th>Net Collected Revenue</th>
                <th>Avg Completion</th>
              </tr>
            </thead>
            <tbody>
              {(data.coursePerformance || []).map((c) => (
                <tr key={c.COURSE_ID}>
                  <td style={{ fontWeight: 600 }}>{c.COURSE_TITLE}</td>
                  <td>{formatCurrency(c.PRICE)}</td>
                  <td><StatusBadge status={c.COURSE_STATUS} /></td>
                  <td>{c.ENROLMENT_COUNT}</td>
                  <td style={{ fontWeight: 700 }}>{formatCurrency(c.NET_REVENUE)}</td>
                  <td>{c.AVG_COMPLETION_PCT}%</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

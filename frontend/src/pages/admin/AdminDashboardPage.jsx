import React, { useEffect, useState } from 'react';
import { Users, UserCheck, BookOpen, ClipboardList, IndianRupee, Wallet, Clock, CheckCircle2 } from 'lucide-react';
import { adminApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { SimpleBarChart } from '../../components/SimpleCharts';
import { useToast } from '../../hooks/useToast';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function AdminDashboardPage() {
  const { error } = useToast();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    adminApi.getDashboard()
      .then(setData)
      .catch((err) => error(extractApiError(err, 'Failed to load admin dashboard')))
      .finally(() => setLoading(false));
  }, [error]);

  if (loading) return <LoadingSpinner label="Loading Admin dashboard from Oracle..." />;
  if (!data) return null;

  const kpis = [
    { label: 'Total Learners', value: data.totalLearners, icon: Users },
    { label: 'Total Instructors', value: data.totalInstructors, icon: UserCheck },
    { label: 'Total Courses', value: data.totalCourses, icon: BookOpen },
    { label: 'Total Enrolments', value: data.totalEnrolments, icon: ClipboardList },
    { label: 'Net Collected Revenue', value: formatCurrency(data.totalRevenue), icon: IndianRupee, title: 'Successful Payments - Refunds (excludes PENDING and FAILED payments)' },
    { label: 'Instructor Payout (Total)', value: formatCurrency(data.totalInstructorEarnings), icon: Wallet, title: 'Total regular payouts and payout adjustments' },
    { label: 'Pending Payout', value: `${data.pendingPayoutCount} (${formatCurrency(data.pendingPayoutAmount)})`, icon: Clock, title: 'Unpaid regular payouts and adjustments' },
    { label: 'Paid Payout', value: `${data.paidPayoutCount} (${formatCurrency(data.paidPayoutAmount)})`, icon: CheckCircle2, title: 'Processed regular payouts and adjustments' }
  ];

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Admin Executive Dashboard</h1>
          <p className="page-subtitle">Live platform metrics, revenue analytics, and payout summaries from Oracle.</p>
        </div>
      </div>

      <div className="grid-4" style={{ marginBottom: 24 }}>
        {kpis.map((k) => {
          const Icon = k.icon;
          return (
            <div key={k.label} className="kpi-card" title={k.title || undefined}>
              <div>
                <div className="kpi-label">{k.label}</div>
                <div className="kpi-value" style={{ fontSize: '1.35rem' }}>{k.value}</div>
              </div>
              <div className="kpi-icon"><Icon size={21} /></div>
            </div>
          );
        })}
      </div>

      <div className="grid-2" style={{ marginBottom: 24 }}>
        <SimpleBarChart
          title="Monthly Net Collected Revenue"
          data={data.monthlyRevenueChart || []}
          labelKey="MONTH_KEY"
          valueKey="NET_REVENUE"
          valueFormatter={(v) => formatCurrency(v)}
        />
        <SimpleBarChart
          title="Popular Courses Chart"
          data={data.popularCoursesChart || []}
          labelKey="COURSE_TITLE"
          valueKey="ENROLMENT_COUNT"
          valueFormatter={(v, row) => `${v} enrolments (${formatCurrency(row.TOTAL_REVENUE)})`}
        />
      </div>

      <div className="card">
        <h3 style={{ margin: '0 0 14px', color: 'var(--navy)' }}>Recent Enrolments</h3>
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>ID</th>
                <th>Learner</th>
                <th>Course</th>
                <th>Enrolled At</th>
                <th>Net Enrolment Value</th>
                <th>Enrolment Status</th>
                <th>Payment</th>
              </tr>
            </thead>
            <tbody>
              {(data.recentEnrolments || []).map((row) => (
                <tr key={row.ENROLMENT_ID}>
                  <td>#{row.ENROLMENT_ID}</td>
                  <td>{row.LEARNER_NAME}</td>
                  <td>{row.COURSE_TITLE}</td>
                  <td>{formatDateTime(row.ENROLLED_AT)}</td>
                  <td>{formatCurrency(row.FINAL_AMOUNT)}</td>
                  <td><StatusBadge status={row.ENROLMENT_STATUS} /></td>
                  <td><StatusBadge status={row.PAYMENT_STATUS} /></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}

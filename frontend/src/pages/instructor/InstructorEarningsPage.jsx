import React, { useEffect, useState } from 'react';
import { Wallet, Clock, CheckCircle2 } from 'lucide-react';
import { instructorApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import { SimpleBarChart } from '../../components/SimpleCharts';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function InstructorEarningsPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.instructorId) { setLoading(false); return; }
    instructorApi.getDashboard(user.instructorId)
      .then(setData)
      .catch((err) => error(extractApiError(err, 'Failed to load earnings')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner />;
  if (!data) return null;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Earnings Dashboard</h1>
          <p className="page-subtitle">Revenue generated across your courses and net payout breakdown.</p>
        </div>
      </div>

      <div className="grid-3" style={{ marginBottom: 24 }}>
        <div className="kpi-card">
          <div>
            <div className="kpi-label">Instructor Payout (Total)</div>
            <div className="kpi-value">{formatCurrency(data.totalEarnings)}</div>
          </div>
          <div className="kpi-icon"><Wallet size={21} /></div>
        </div>
        <div className="kpi-card">
          <div>
            <div className="kpi-label">Pending Payout</div>
            <div className="kpi-value">{formatCurrency(data.pendingPayoutAmount)}</div>
          </div>
          <div className="kpi-icon"><Clock size={21} /></div>
        </div>
        <div className="kpi-card">
          <div>
            <div className="kpi-label">Paid Payout</div>
            <div className="kpi-value">{formatCurrency(data.paidPayoutAmount)}</div>
          </div>
          <div className="kpi-icon"><CheckCircle2 size={21} /></div>
        </div>
      </div>

      <SimpleBarChart
        title="Net Collected Revenue by Course"
        data={data.coursePerformance || []}
        labelKey="COURSE_TITLE"
        valueKey="NET_REVENUE"
        valueFormatter={(v, row) => `${formatCurrency(v)} (${row.ENROLMENT_COUNT} enrolments)`}
      />
    </div>
  );
}

import React, { useEffect, useState } from 'react';
import { instructorApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function InstructorLearnersPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.instructorId) { setLoading(false); return; }
    instructorApi.getEnrolledLearners(user.instructorId)
      .then((res) => setRows(res || []))
      .catch((err) => error(extractApiError(err, 'Failed to load enrolled learners')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Enrolled Learners</h1>
          <p className="page-subtitle">Students enrolled across your courses and their Oracle completion percentages.</p>
        </div>
      </div>

      {rows.length === 0 ? <EmptyState title="No enrolled learners yet" /> : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Learner</th>
                  <th>Email</th>
                  <th>Course</th>
                  <th>Enrolled At</th>
                  <th>Net Enrolment Value</th>
                  <th>Payment</th>
                  <th>Completion</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.ENROLMENT_ID}>
                    <td style={{ fontWeight: 600 }}>{r.LEARNER_NAME}</td>
                    <td>{r.LEARNER_EMAIL}</td>
                    <td>{r.COURSE_TITLE}</td>
                    <td>{formatDateTime(r.ENROLLED_AT)}</td>
                    <td>{formatCurrency(r.FINAL_AMOUNT)}</td>
                    <td><StatusBadge status={r.PAYMENT_STATUS} /></td>
                    <td style={{ minWidth: 140 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <div className="progress-track">
                          <div className="progress-fill" style={{ width: `${r.COMPLETION_PERCENTAGE || 0}%` }} />
                        </div>
                        <span style={{ fontSize: '0.82rem', fontWeight: 700 }}>{r.COMPLETION_PERCENTAGE || 0}%</span>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}

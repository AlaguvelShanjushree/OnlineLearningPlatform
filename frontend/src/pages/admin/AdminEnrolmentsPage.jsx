import React, { useCallback, useEffect, useState } from 'react';
import { adminApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import Pagination from '../../components/Pagination';
import EmptyState from '../../components/EmptyState';
import { useToast } from '../../hooks/useToast';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function AdminEnrolmentsPage() {
  const { error } = useToast();
  const [rows, setRows] = useState([]);
  const [pageInfo, setPageInfo] = useState(null);
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const [paymentStatus, setPaymentStatus] = useState('');
  const [loading, setLoading] = useState(true);

  const load = useCallback(() => {
    setLoading(true);
    adminApi.listEnrolments({
      page, size: 15,
      status: status || undefined,
      paymentStatus: paymentStatus || undefined
    })
      .then((res) => {
        setRows(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load enrolments')))
      .finally(() => setLoading(false));
  }, [page, status, paymentStatus, error]);

  useEffect(() => { load(); }, [load]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Enrolment Management</h1>
          <p className="page-subtitle">Track all learner course enrolments, applied discounts, and payment statuses.</p>
        </div>
      </div>

      <div className="card filter-bar">
        <select className="form-control" style={{ width: 200 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All Enrolment Statuses</option>
          <option value="ACTIVE">ACTIVE</option>
          <option value="COMPLETED">COMPLETED</option>
          <option value="CANCELLED">CANCELLED</option>
        </select>
        <select className="form-control" style={{ width: 200 }} value={paymentStatus} onChange={(e) => { setPaymentStatus(e.target.value); setPage(0); }}>
          <option value="">All Payment Statuses</option>
          <option value="PAID">PAID</option>
          <option value="PENDING">PENDING</option>
          <option value="REFUNDED">REFUNDED</option>
        </select>
      </div>

      {loading ? <LoadingSpinner /> : rows.length === 0 ? <EmptyState title="No enrolments found" /> : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Learner</th>
                  <th>Course</th>
                  <th>Enrolled At</th>
                  <th>Gross Enrolment Value</th>
                  <th>Discount Amount</th>
                  <th>Net Enrolment Value</th>
                  <th>Status</th>
                  <th>Payment</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.id}>
                    <td>#{r.id}</td>
                    <td style={{ fontWeight: 600 }}>{r.learnerName}</td>
                    <td>{r.courseTitle}</td>
                    <td>{formatDateTime(r.enrolledAt)}</td>
                    <td>{formatCurrency(r.originalAmount)}</td>
                    <td>{formatCurrency(r.discountAmount)}</td>
                    <td style={{ fontWeight: 700 }}>{formatCurrency(r.finalAmount)}</td>
                    <td><StatusBadge status={r.status} /></td>
                    <td><StatusBadge status={r.paymentStatus} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination pageInfo={pageInfo} page={page} onPageChange={setPage} />
        </div>
      )}
    </div>
  );
}

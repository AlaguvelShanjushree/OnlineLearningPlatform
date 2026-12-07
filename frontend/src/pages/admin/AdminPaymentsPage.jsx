import React, { useCallback, useEffect, useState } from 'react';
import { RotateCcw } from 'lucide-react';
import { adminApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import Pagination from '../../components/Pagination';
import EmptyState from '../../components/EmptyState';
import { useToast } from '../../hooks/useToast';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function AdminPaymentsPage() {
  const { success, error } = useToast();
  const [rows, setRows] = useState([]);
  const [pageInfo, setPageInfo] = useState(null);
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);

  const [refundTarget, setRefundTarget] = useState(null);
  const [refundAmount, setRefundAmount] = useState('');
  const [saving, setSaving] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    adminApi.listPayments({ page, size: 15, status: status || undefined })
      .then((res) => {
        setRows(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load payments')))
      .finally(() => setLoading(false));
  }, [page, status, error]);

  useEffect(() => { load(); }, [load]);

  const openRefund = (p) => {
    setRefundTarget(p);
    setRefundAmount(String(p.amount));
  };

  const handleRefund = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await adminApi.refundPayment(refundTarget.id, Number(refundAmount));
      success('Payment refunded successfully.');
      setRefundTarget(null);
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to process refund'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Payment Management</h1>
          <p className="page-subtitle">Monitor transactions, payment methods, and process eligible refunds.</p>
        </div>
      </div>

      <div className="card filter-bar">
        <select className="form-control" style={{ width: 200 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All Payment Statuses</option>
          <option value="SUCCESS">SUCCESS</option>
          <option value="PENDING">PENDING</option>
          <option value="FAILED">FAILED</option>
          <option value="REFUNDED">REFUNDED</option>
        </select>
      </div>

      {loading ? <LoadingSpinner /> : rows.length === 0 ? <EmptyState title="No payments found" /> : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Txn Ref</th>
                  <th>Learner</th>
                  <th>Course</th>
                  <th>Method</th>
                  <th>Amount</th>
                  <th>Refund</th>
                  <th>Date</th>
                  <th>Status</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((p) => (
                  <tr key={p.id}>
                    <td>#{p.id}</td>
                    <td><code>{p.transactionReference || '—'}</code></td>
                    <td>{p.learnerName || `Enrolment #${p.enrolmentId}`}</td>
                    <td>{p.courseTitle || '—'}</td>
                    <td><span className="badge badge-info">{p.method}</span></td>
                    <td style={{ fontWeight: 700 }}>{formatCurrency(p.amount)}</td>
                    <td>{formatCurrency(p.refundAmount)}</td>
                    <td>{formatDateTime(p.paymentDate)}</td>
                    <td><StatusBadge status={p.status} /></td>
                    <td>
                      {p.status === 'SUCCESS' ? (
                        <button type="button" className="btn btn-outline btn-sm" onClick={() => openRefund(p)}>
                          <RotateCcw size={14} /> Refund
                        </button>
                      ) : '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <Pagination pageInfo={pageInfo} page={page} onPageChange={setPage} />
        </div>
      )}

      {refundTarget && (
        <div className="modal-backdrop" onClick={() => setRefundTarget(null)}>
          <div className="modal-card" style={{ maxWidth: 460 }} onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Process Refund</h3>
            <p style={{ color: 'var(--muted)', fontSize: '0.9rem' }}>
              Payment #{refundTarget.id} ({refundTarget.transactionReference}) • Max {formatCurrency(refundTarget.amount)}
            </p>
            {(refundTarget.enrolmentStatus === 'COMPLETED' || refundTarget.certificateIssued) ? (
              <div style={{ padding: '10px 12px', borderRadius: 8, background: '#fef3c7', color: '#92400e', fontSize: '0.84rem', marginBottom: 14 }}>
                <strong>Completed / Certified Course Policy:</strong> Full refunds are blocked once a course is completed or a certificate is issued. Only partial fee adjustments (&lt; {formatCurrency(refundTarget.amount)}) are permitted, and the certificate remains valid.
              </div>
            ) : (
              <div style={{ padding: '10px 12px', borderRadius: 8, background: 'var(--bg)', color: 'var(--muted)', fontSize: '0.84rem', marginBottom: 14 }}>
                <strong>Incomplete Course Policy:</strong> A full refund ({formatCurrency(refundTarget.amount)}) cancels the enrolment and revokes course access. A partial refund preserves active access.
              </div>
            )}
            <form onSubmit={handleRefund}>
              <div className="form-group">
                <label className="form-label">Refund Amount (INR)</label>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  max={(refundTarget.enrolmentStatus === 'COMPLETED' || refundTarget.certificateIssued)
                    ? Number((Number(refundTarget.amount) - 0.01).toFixed(2))
                    : refundTarget.amount}
                  className="form-control"
                  value={refundAmount}
                  onChange={(e) => setRefundAmount(e.target.value)}
                  required
                />
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-outline" onClick={() => setRefundTarget(null)}>Cancel</button>
                <button type="submit" className="btn btn-danger" disabled={saving}>{saving ? 'Processing...' : 'Confirm Refund'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

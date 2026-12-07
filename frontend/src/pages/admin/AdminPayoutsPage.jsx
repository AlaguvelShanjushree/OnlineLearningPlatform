import React, { useCallback, useEffect, useState } from 'react';
import { Calculator, CheckCircle2, Eye, ShieldAlert } from 'lucide-react';
import { adminApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import Pagination from '../../components/Pagination';
import ConfirmDialog from '../../components/ConfirmDialog';
import EmptyState from '../../components/EmptyState';
import { useToast } from '../../hooks/useToast';
import { extractApiError, formatCurrency, formatDateTime, formatMonth } from '../../utils/formatters';

export default function AdminPayoutsPage() {
  const { success, error } = useToast();
  const [rows, setRows] = useState([]);
  const [pageInfo, setPageInfo] = useState(null);
  const [page, setPage] = useState(0);
  const [status, setStatus] = useState('');
  const [loading, setLoading] = useState(true);

  const [month, setMonth] = useState(() => new Date().toISOString().slice(0, 7));
  const [previewRows, setPreviewRows] = useState(null);
  const [previewing, setPreviewing] = useState(false);
  const [confirmGenerate, setConfirmGenerate] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [confirmPaidTarget, setConfirmPaidTarget] = useState(null);
  const [markingPaid, setMarkingPaid] = useState(false);

  const load = useCallback(() => {
    setLoading(true);
    adminApi.listPayouts({ page, size: 15, status: status || undefined })
      .then((res) => {
        setRows(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load instructor payouts')))
      .finally(() => setLoading(false));
  }, [page, status, error]);

  useEffect(() => { load(); }, [load]);

  const handlePreview = async () => {
    setPreviewing(true);
    try {
      const data = await adminApi.previewPayouts(`${month}-01`);
      setPreviewRows(data || []);
    } catch (err) {
      error(extractApiError(err, 'Failed to preview monthly payout'));
    } finally {
      setPreviewing(false);
    }
  };

  const handleGenerate = async () => {
    setGenerating(true);
    try {
      const res = await adminApi.generatePayouts(`${month}-01`);
      success(res.message || 'Monthly payout generation completed.');
      setConfirmGenerate(false);
      setPreviewRows(null);
      load();
    } catch (err) {
      error(extractApiError(err, 'Monthly payout generation blocked or failed'));
      setConfirmGenerate(false);
    } finally {
      setGenerating(false);
    }
  };

  const handleMarkPaid = async () => {
    if (!confirmPaidTarget) return;
    setMarkingPaid(true);
    try {
      await adminApi.markPayoutPaid(confirmPaidTarget.id);
      success(`Payout #${confirmPaidTarget.id} marked as PAID.`);
      setConfirmPaidTarget(null);
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to mark payout as PAID'));
    } finally {
      setMarkingPaid(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Instructor Payout Management</h1>
          <p className="page-subtitle">Preview, safely generate monthly payouts via Oracle PL/SQL, and mark payouts as PAID.</p>
        </div>
      </div>

      {/* Monthly Payout Generator Card */}
      <div className="card" style={{ marginBottom: 22 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 14, alignItems: 'flex-end' }}>
          <div>
            <h3 style={{ margin: '0 0 6px', color: 'var(--navy)' }}>Monthly Payout Generator</h3>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontSize: '0.85rem', color: 'var(--warning)' }}>
              <ShieldAlert size={16} />
              <span>Protected: Generation is automatically blocked if the selected month already contains PAID records.</span>
            </div>
          </div>
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
            <input
              type="month"
              className="form-control"
              style={{ width: 175 }}
              value={month}
              onChange={(e) => setMonth(e.target.value)}
            />
            <button type="button" className="btn btn-outline" onClick={handlePreview} disabled={previewing}>
              <Eye size={16} /> {previewing ? 'Loading...' : 'Preview Month'}
            </button>
            <button type="button" className="btn btn-primary" onClick={() => setConfirmGenerate(true)}>
              <Calculator size={16} /> Generate Payouts
            </button>
          </div>
        </div>

        {previewRows && (
          <div style={{ marginTop: 18, paddingTop: 16, borderTop: '1px solid var(--border)' }}>
            <h4 style={{ margin: '0 0 10px', color: 'var(--navy)' }}>Read-Only Payout Preview for {formatMonth(month)}</h4>
            {previewRows.length === 0 ? (
              <p style={{ color: 'var(--muted)', margin: 0 }}>No eligible payments found for {formatMonth(month)}.</p>
            ) : (
              <div className="table-wrap">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Instructor</th>
                      <th>Successful Collections</th>
                      <th>Instructor Revenue Share</th>
                      <th>Refund Amount</th>
                      <th>Instructor Payout</th>
                      <th>Current Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {previewRows.map((p) => (
                      <tr key={p.instructorId}>
                        <td style={{ fontWeight: 600 }}>{p.instructorName}</td>
                        <td>{formatCurrency(p.totalRevenue)}</td>
                        <td>{p.revenueSharePct}%</td>
                        <td>{formatCurrency(p.refundAmount)}</td>
                        <td style={{ fontWeight: 700, color: 'var(--primary)' }}>{formatCurrency(p.calculatedPayoutAmount)}</td>
                        <td><StatusBadge status={p.existingStatus} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        )}
      </div>

      {/* Filter & Table */}
      <div className="card filter-bar">
        <select className="form-control" style={{ width: 200 }} value={status} onChange={(e) => { setStatus(e.target.value); setPage(0); }}>
          <option value="">All Payout Statuses</option>
          <option value="PENDING">PENDING</option>
          <option value="PAID">PAID</option>
          <option value="FAILED">FAILED</option>
        </select>
      </div>

      {loading ? <LoadingSpinner /> : rows.length === 0 ? <EmptyState title="No payout records found" /> : (
        <div className="card">
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>ID</th>
                  <th>Instructor</th>
                  <th>Payout Month</th>
                  <th>Successful Collections</th>
                  <th>Instructor Revenue Share</th>
                  <th>Refund Amount</th>
                  <th>Instructor Payout</th>
                  <th>Status</th>
                  <th>Paid At</th>
                  <th>Action</th>
                </tr>
              </thead>
              <tbody>
                {rows.map((r) => (
                  <tr key={r.id}>
                    <td>#{r.id}</td>
                    <td style={{ fontWeight: 600 }}>{r.instructorName}</td>
                    <td>{formatMonth(r.payoutMonth)}</td>
                    <td>{formatCurrency(r.totalRevenue)}</td>
                    <td>{r.revenueSharePct}%</td>
                    <td>{formatCurrency(r.refundAmount)}</td>
                    <td style={{ fontWeight: 800, color: 'var(--navy)' }}>{formatCurrency(r.payoutAmount)}</td>
                    <td><StatusBadge status={r.payoutStatus} /></td>
                    <td>{formatDateTime(r.paidAt)}</td>
                    <td>
                      {r.payoutStatus !== 'PAID' ? (
                        <button type="button" className="btn btn-success btn-sm" onClick={() => setConfirmPaidTarget(r)}>
                          <CheckCircle2 size={14} /> Mark Paid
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

      <ConfirmDialog
        open={confirmGenerate}
        variant="primary"
        title="Generate Monthly Payouts"
        message={`Invoke Oracle procedure GENERATE_MONTHLY_PAYOUT for ${month}-01? If any PAID record exists for this month, the backend safety check will block execution.`}
        confirmText="Generate Now"
        loading={generating}
        onConfirm={handleGenerate}
        onCancel={() => setConfirmGenerate(false)}
      />

      <ConfirmDialog
        open={Boolean(confirmPaidTarget)}
        variant="primary"
        title="Mark Payout as PAID"
        message={`Confirm payout #${confirmPaidTarget?.id} of ${formatCurrency(confirmPaidTarget?.payoutAmount)} to ${confirmPaidTarget?.instructorName} as PAID?`}
        confirmText="Mark as PAID"
        loading={markingPaid}
        onConfirm={handleMarkPaid}
        onCancel={() => setConfirmPaidTarget(null)}
      />
    </div>
  );
}

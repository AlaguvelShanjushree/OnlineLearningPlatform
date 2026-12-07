import React, { useCallback, useEffect, useState } from 'react';
import { Plus, Tag } from 'lucide-react';
import { adminApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError, formatDate } from '../../utils/formatters';

export default function AdminSettingsPage() {
  const { user } = useAuth();
  const { success, error } = useToast();
  const [coupons, setCoupons] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [form, setForm] = useState({
    code: '',
    discountPct: 15,
    validFrom: new Date().toISOString().slice(0, 10),
    validUntil: '2027-12-31',
    usageLimit: 50,
    singleUse: 'N',
    status: 'ACTIVE'
  });
  const [saving, setSaving] = useState(false);

  const loadCoupons = useCallback(() => {
    setLoading(true);
    adminApi.listCoupons({ size: 50 })
      .then((res) => setCoupons(res.content || []))
      .catch((err) => error(extractApiError(err, 'Failed to load coupons')))
      .finally(() => setLoading(false));
  }, [error]);

  useEffect(() => { loadCoupons(); }, [loadCoupons]);

  const handleCreateCoupon = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      await adminApi.createCoupon({
        ...form,
        discountPct: Number(form.discountPct),
        usageLimit: Number(form.usageLimit)
      });
      success('Coupon created.');
      setModalOpen(false);
      loadCoupons();
    } catch (err) {
      error(extractApiError(err, 'Failed to create coupon'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Profile &amp; Coupon Settings</h1>
          <p className="page-subtitle">Admin account details and promotional coupon configuration.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={() => setModalOpen(true)}>
          <Plus size={16} /> Create Coupon
        </button>
      </div>

      <div className="card" style={{ marginBottom: 22 }}>
        <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Administrator Profile</h3>
        <div className="grid-3">
          <div><div className="kpi-label">Name</div><strong>{user?.fullName}</strong></div>
          <div><div className="kpi-label">Email</div><strong>{user?.email}</strong></div>
          <div><div className="kpi-label">Role</div><StatusBadge status={user?.role} /></div>
        </div>
      </div>

      <div className="card">
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14 }}>
          <Tag size={18} color="var(--primary)" />
          <h3 style={{ margin: 0, color: 'var(--navy)' }}>Promotional Coupons</h3>
        </div>
        {loading ? <LoadingSpinner /> : (
          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Code</th>
                  <th>Discount %</th>
                  <th>Valid Window</th>
                  <th>Usage</th>
                  <th>Single Use</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {coupons.map((c) => (
                  <tr key={c.id}>
                    <td><strong>{c.code}</strong></td>
                    <td>{c.discountPct}%</td>
                    <td>{formatDate(c.validFrom)} – {formatDate(c.validUntil)}</td>
                    <td>{c.timesUsed} / {c.usageLimit}</td>
                    <td><StatusBadge status={c.singleUse} /></td>
                    <td><StatusBadge status={c.status} /></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      {modalOpen && (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Create Coupon</h3>
            <form onSubmit={handleCreateCoupon}>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Coupon Code</label>
                  <input className="form-control" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value.toUpperCase() })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Discount %</label>
                  <input type="number" step="0.01" min="0.01" max="100" className="form-control" value={form.discountPct} onChange={(e) => setForm({ ...form, discountPct: e.target.value })} required />
                </div>
              </div>
              <div className="grid-2">
                <div className="form-group">
                  <label className="form-label">Valid From</label>
                  <input type="date" className="form-control" value={form.validFrom} onChange={(e) => setForm({ ...form, validFrom: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Valid Until</label>
                  <input type="date" className="form-control" value={form.validUntil} onChange={(e) => setForm({ ...form, validUntil: e.target.value })} required />
                </div>
              </div>
              <div className="grid-3">
                <div className="form-group">
                  <label className="form-label">Usage Limit</label>
                  <input type="number" min="1" className="form-control" value={form.usageLimit} onChange={(e) => setForm({ ...form, usageLimit: e.target.value })} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Single Use</label>
                  <select className="form-control" value={form.singleUse} onChange={(e) => setForm({ ...form, singleUse: e.target.value })}>
                    <option value="N">N</option>
                    <option value="Y">Y</option>
                  </select>
                </div>
                <div className="form-group">
                  <label className="form-label">Status</label>
                  <select className="form-control" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                  </select>
                </div>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Create'}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

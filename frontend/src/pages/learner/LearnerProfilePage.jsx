import React, { useEffect, useState } from 'react';
import { Save } from 'lucide-react';
import { learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError, formatDateTime } from '../../utils/formatters';

export default function LearnerProfilePage() {
  const { user } = useAuth();
  const { success, error } = useToast();
  const [profile, setProfile] = useState(null);
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', status: 'ACTIVE' });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    learnerApi.getProfile(user.learnerId)
      .then((res) => {
        setProfile(res);
        setForm({ firstName: res.firstName, lastName: res.lastName, email: res.email, status: res.status });
      })
      .catch((err) => error(extractApiError(err, 'Failed to load profile')))
      .finally(() => setLoading(false));
  }, [user, error]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const updated = await learnerApi.updateProfile(user.learnerId, form);
      setProfile(updated);
      success('Profile updated successfully.');
    } catch (err) {
      error(extractApiError(err, 'Failed to update profile'));
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <LoadingSpinner />;
  if (!profile) return null;

  return (
    <div style={{ maxWidth: 640 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Profile</h1>
          <p className="page-subtitle">Manage your learner profile details stored in Oracle.</p>
        </div>
        <StatusBadge status={profile.status} />
      </div>

      <div className="card">
        <div style={{ marginBottom: 16, fontSize: '0.88rem', color: 'var(--muted)' }}>
          Registered at: <strong>{formatDateTime(profile.registeredAt)}</strong>
        </div>
        <form onSubmit={handleSave}>
          <div className="grid-2">
            <div className="form-group">
              <label className="form-label">First Name</label>
              <input className="form-control" value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} required />
            </div>
            <div className="form-group">
              <label className="form-label">Last Name</label>
              <input className="form-control" value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} required />
            </div>
          </div>
          <div className="form-group">
            <label className="form-label">Email Address</label>
            <input type="email" className="form-control" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
          </div>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            <Save size={16} /> {saving ? 'Saving...' : 'Save Profile'}
          </button>
        </form>
      </div>
    </div>
  );
}

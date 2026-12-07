import React, { useEffect, useState } from 'react';
import { instructorApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError } from '../../utils/formatters';

export default function InstructorProfilePage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.instructorId) { setLoading(false); return; }
    instructorApi.getProfile(user.instructorId)
      .then(setProfile)
      .catch((err) => error(extractApiError(err, 'Failed to load profile')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner />;
  if (!profile) return null;

  return (
    <div style={{ maxWidth: 640 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Instructor Profile</h1>
          <p className="page-subtitle">Your verified instructor account and revenue share agreement.</p>
        </div>
      </div>

      <div className="card">
        <div className="grid-2">
          <div className="form-group">
            <div className="kpi-label">Full Name</div>
            <strong>{profile.fullName}</strong>
          </div>
          <div className="form-group">
            <div className="kpi-label">Email Address</div>
            <strong>{profile.email}</strong>
          </div>
          <div className="form-group">
            <div className="kpi-label">Revenue Share %</div>
            <span className="badge badge-purple">{profile.revenueSharePct}%</span>
          </div>
          <div className="form-group">
            <div className="kpi-label">Status</div>
            <StatusBadge status={profile.status} />
          </div>
        </div>
      </div>
    </div>
  );
}

import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Award, Printer, ExternalLink } from 'lucide-react';
import { learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import EmptyState from '../../components/EmptyState';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError, formatDateTime } from '../../utils/formatters';

export default function LearnerCertificatesPage() {
  const { user } = useAuth();
  const { error } = useToast();
  const [certs, setCerts] = useState([]);
  const [preview, setPreview] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    learnerApi.listCertificates(user.learnerId)
      .then((res) => setCerts(res || []))
      .catch((err) => error(extractApiError(err, 'Failed to load certificates')))
      .finally(() => setLoading(false));
  }, [user, error]);

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Certificates</h1>
          <p className="page-subtitle">Automatically issued by Oracle when you complete 100% of a course&apos;s lessons.</p>
        </div>
      </div>

      {certs.length === 0 ? (
        <EmptyState
          title="No certificates earned yet"
          message="Complete all lessons in an enrolled course to earn your certificate."
          action={<Link to="/learner/courses" className="btn btn-primary btn-sm">Go to My Courses</Link>}
        />
      ) : (
        <div className="grid-2">
          {certs.map((c) => (
            <div key={c.id} className="card" style={{ borderTop: '4px solid var(--primary)' }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start', gap: 12 }}>
                <div>
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', alignItems: 'center' }}>
                    <span className="badge badge-success">{c.completionPercentage}% Completed</span>
                    {c.certificateStatus && <StatusBadge status={c.certificateStatus} />}
                  </div>
                  <h3 style={{ margin: '10px 0 6px', color: 'var(--navy)' }}>{c.courseTitle}</h3>
                  <div style={{ fontSize: '0.86rem', color: 'var(--muted)' }}>
                    Certificate No: <code>{c.certificateNumber}</code>
                  </div>
                  <div style={{ fontSize: '0.84rem', color: 'var(--muted)', marginTop: 4 }}>
                    Issued on {formatDateTime(c.issuedAt)}
                  </div>
                  {c.policyNote && (
                    <div style={{ fontSize: '0.8rem', color: 'var(--muted)', marginTop: 6 }}>
                      {c.policyNote}
                    </div>
                  )}
                </div>
                <Award size={36} color="var(--secondary)" />
              </div>
              <div style={{ display: 'flex', gap: 10, marginTop: 16 }}>
                <button type="button" className="btn btn-primary btn-sm" onClick={() => setPreview(c)}>
                  <Printer size={14} /> View / Print Certificate
                </button>
                <Link to={`/certificates/verify/${c.certificateNumber}`} className="btn btn-outline btn-sm">
                  <ExternalLink size={14} /> Verify Link
                </Link>
              </div>
            </div>
          ))}
        </div>
      )}

      {preview && (
        <div className="modal-backdrop" onClick={() => setPreview(null)}>
          <div className="modal-card" style={{ maxWidth: 680, textAlign: 'center', padding: 36 }} onClick={(e) => e.stopPropagation()}>
            <div style={{ border: '3px double var(--primary)', borderRadius: 14, padding: 28 }}>
              <Award size={48} color="var(--secondary)" />
              <div style={{ textTransform: 'uppercase', letterSpacing: '0.14em', fontSize: '0.8rem', color: 'var(--primary)', fontWeight: 700, marginTop: 8 }}>
                Certificate of Completion
              </div>
              <h2 style={{ margin: '12px 0 6px', fontSize: '1.9rem', color: 'var(--navy)' }}>{preview.learnerName}</h2>
              <p style={{ color: 'var(--muted)', margin: '0 0 12px' }}>has successfully completed all lessons of</p>
              <h3 style={{ margin: '0 0 18px', color: 'var(--secondary)' }}>{preview.courseTitle}</h3>
              <div style={{ fontSize: '0.85rem', color: 'var(--muted)' }}>
                Certificate ID: <strong>{preview.certificateNumber}</strong> • Issued: {formatDateTime(preview.issuedAt)}
              </div>
            </div>
            <div style={{ display: 'flex', justifyContent: 'center', gap: 10, marginTop: 18 }}>
              <button type="button" className="btn btn-primary" onClick={() => window.print()}>
                <Printer size={15} /> Print / Save PDF
              </button>
              <button type="button" className="btn btn-outline" onClick={() => setPreview(null)}>Close</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}

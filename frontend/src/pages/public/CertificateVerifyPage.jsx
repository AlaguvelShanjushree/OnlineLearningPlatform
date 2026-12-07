import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { Award, CheckCircle2, AlertTriangle } from 'lucide-react';
import { learnerApi } from '../../services/platformService';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError, formatCurrency, formatDateTime } from '../../utils/formatters';

export default function CertificateVerifyPage() {
  const { certificateNumber } = useParams();
  const [cert, setCert] = useState(null);
  const [errMsg, setErrMsg] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    learnerApi.verifyCertificate(certificateNumber)
      .then(setCert)
      .catch((err) => setErrMsg(extractApiError(err, 'Certificate not found')))
      .finally(() => setLoading(false));
  }, [certificateNumber]);

  if (loading) return <div className="container"><LoadingSpinner label="Verifying certificate..." /></div>;

  const isRevoked = cert?.certificateStatus === 'REVOKED';

  return (
    <div className="container" style={{ paddingTop: 48, display: 'flex', justifyContent: 'center' }}>
      <div className="card" style={{ maxWidth: 620, width: '100%', textAlign: 'center', padding: 36 }}>
        {cert ? (
          <>
            <Award size={48} color={isRevoked ? 'var(--danger)' : 'var(--success)'} style={{ marginBottom: 10 }} />
            <div style={{ display: 'inline-flex', alignItems: 'center', gap: 6, color: isRevoked ? 'var(--danger)' : 'var(--success)', fontWeight: 700, marginBottom: 8 }}>
              {isRevoked ? <AlertTriangle size={18} /> : <CheckCircle2 size={18} />}
              {isRevoked ? 'Revoked Certificate' : 'Verified Oracle Certificate'}
            </div>
            <div style={{ marginBottom: 10 }}>
              <StatusBadge status={cert.certificateStatus || 'VALID'} />
            </div>
            <h1 style={{ margin: '4px 0 8px', color: 'var(--navy)' }}>{cert.learnerName}</h1>
            <p style={{ color: 'var(--muted)', margin: '0 0 18px' }}>
              Successfully completed <strong>{cert.courseTitle}</strong> ({cert.completionPercentage}%)
            </p>
            <div style={{ background: 'var(--bg)', padding: 14, borderRadius: 10, fontSize: '0.9rem' }}>
              <div><strong>Certificate Number:</strong> {cert.certificateNumber}</div>
              <div><strong>Issued At:</strong> {formatDateTime(cert.issuedAt)}</div>
              {cert.enrolmentStatus && (
                <div><strong>Enrolment Status:</strong> {cert.enrolmentStatus} • <strong>Payment Status:</strong> {cert.paymentStatus}</div>
              )}
              {Number(cert.refundAmount || 0) > 0 && (
                <div><strong>Partial Refund Recorded:</strong> {formatCurrency(cert.refundAmount)}</div>
              )}
              {cert.policyNote && (
                <div style={{ marginTop: 8, color: 'var(--muted)', fontSize: '0.82rem' }}>{cert.policyNote}</div>
              )}
            </div>
          </>
        ) : (
          <p style={{ color: 'var(--danger)', fontWeight: 600 }}>{errMsg}</p>
        )}
      </div>
    </div>
  );
}

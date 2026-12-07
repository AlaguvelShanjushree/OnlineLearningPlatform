import React from 'react';

export default function StatusBadge({ status }) {
  const s = String(status || '').toUpperCase();
  let cls = 'badge-muted';
  if (['ACTIVE', 'PAID', 'SUCCESS', 'COMPLETED', 'PASSED', 'VALID', 'Y'].includes(s)) {
    cls = 'badge-success';
  } else if (['PENDING', 'IN_PROGRESS', 'DRAFT', 'VALID_PARTIAL_REFUND'].includes(s)) {
    cls = 'badge-warning';
  } else if (['FAILED', 'INACTIVE', 'CANCELLED', 'REFUNDED', 'REVOKED', 'N'].includes(s)) {
    cls = 'badge-danger';
  }
  return <span className={`badge ${cls}`}>{s || 'N/A'}</span>;
}

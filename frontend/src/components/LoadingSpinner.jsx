import React from 'react';

export default function LoadingSpinner({ label = 'Loading data...' }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12, padding: '42px 16px' }}>
      <div className="spinner" />
      <span style={{ color: 'var(--muted)', fontSize: '0.9rem', fontWeight: 500 }}>{label}</span>
    </div>
  );
}

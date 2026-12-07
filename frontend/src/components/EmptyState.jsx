import React from 'react';
import { Inbox } from 'lucide-react';

export default function EmptyState({ title = 'No records found', message = 'Nothing matches your current view.', action }) {
  return (
    <div className="card" style={{ textAlign: 'center', padding: '42px 24px' }}>
      <div style={{
        width: 54, height: 54, borderRadius: 16, margin: '0 auto 14px',
        background: '#eff6ff', color: 'var(--primary)', display: 'grid', placeItems: 'center'
      }}>
        <Inbox size={26} />
      </div>
      <h3 style={{ margin: '0 0 6px', color: 'var(--navy)' }}>{title}</h3>
      <p style={{ margin: '0 0 18px', color: 'var(--muted)', fontSize: '0.92rem' }}>{message}</p>
      {action}
    </div>
  );
}
